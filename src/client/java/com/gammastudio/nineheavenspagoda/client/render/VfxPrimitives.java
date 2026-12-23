package com.gammastudio.nineheavenspagoda.client.render;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;

/**
 * Reusable zero-bloat batched VFX draw calls: horizontal formations, vertical energy beams,
 * sky vortices, diagonal golden sealing chains, octagonal Heavenly Barrier dome, and particle orbs.
 */
public final class VfxPrimitives {
    private VfxPrimitives() {}

    public static void drawHorizontalQuad(Matrix4f mat, Identifier tex, float y, float halfSize,
                                          float rotRad, float r, float g, float b, float a) {
        if (a <= 0.01f) return;
        RenderSystem.setShader(GameRenderer::getPositionTexColorProgram);
        RenderSystem.setShaderTexture(0, tex);
        float c = (float) Math.cos(rotRad) * halfSize;
        float s = (float) Math.sin(rotRad) * halfSize;
        BufferBuilder buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
        buf.vertex(mat, -c + s, y, -s - c).texture(0f, 0f).color(r, g, b, a);
        buf.vertex(mat,  c + s, y,  s - c).texture(1f, 0f).color(r, g, b, a);
        buf.vertex(mat,  c - s, y,  s + c).texture(1f, 1f).color(r, g, b, a);
        buf.vertex(mat, -c - s, y, -s + c).texture(0f, 1f).color(r, g, b, a);
        BuiltBuffer built = buf.endNullable();
        if (built != null) BufferRenderer.drawWithGlobalProgram(built);
    }

    public static void drawVerticalBeamCylinder(Matrix4f mat, Identifier tex,
                                                float yBottom, float yTop, float radius, int sides,
                                                float vScroll, float r, float g, float b, float a) {
        if (a <= 0.01f || radius <= 0.001f) return;
        RenderSystem.setShader(GameRenderer::getPositionTexColorProgram);
        RenderSystem.setShaderTexture(0, tex);
        BufferBuilder buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
        float v0 = vScroll;
        float v1 = vScroll + Math.max(1f, (yTop - yBottom) / (radius * 4.5f));
        for (int i = 0; i < sides; i++) {
            double a0 = (i / (double) sides) * Math.PI * 2.0;
            double a1 = ((i + 1) / (double) sides) * Math.PI * 2.0;
            float x0 = (float) Math.cos(a0) * radius;
            float z0 = (float) Math.sin(a0) * radius;
            float x1 = (float) Math.cos(a1) * radius;
            float z1 = (float) Math.sin(a1) * radius;
            buf.vertex(mat, x0, yBottom, z0).texture(0f, v0).color(r, g, b, a);
            buf.vertex(mat, x1, yBottom, z1).texture(1f, v0).color(r, g, b, a);
            buf.vertex(mat, x1, yTop, z1).texture(1f, v1).color(r, g, b, a);
            buf.vertex(mat, x0, yTop, z0).texture(0f, v1).color(r, g, b, a);
        }
        BuiltBuffer built = buf.endNullable();
        if (built != null) BufferRenderer.drawWithGlobalProgram(built);
    }

    public static void drawChainBatch(Matrix4f mat, Identifier chainTex, int count,
                                      float topY, float topRadius, float bottomY, float bottomRadius,
                                      float width, float scroll, float alpha) {
        if (count <= 0 || alpha <= 0.01f) return;
        RenderSystem.setShader(GameRenderer::getPositionTexColorProgram);
        RenderSystem.setShaderTexture(0, chainTex);
        BufferBuilder buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
        for (int i = 0; i < count; i++) {
            double ang = (i / (double) count) * Math.PI * 2.0;
            float cx = (float) Math.cos(ang);
            float cz = (float) Math.sin(ang);
            float tx = -cz * width;
            float tz =  cx * width;
            float xTop = cx * topRadius;
            float zTop = cz * topRadius;
            float xBot = cx * bottomRadius;
            float zBot = cz * bottomRadius;
            float lenV = Math.max(4f, (topY - bottomY) / (width * 6.0f));
            buf.vertex(mat, xBot - tx, bottomY, zBot - tz).texture(0f, scroll).color(1f, 0.88f, 0.42f, alpha);
            buf.vertex(mat, xBot + tx, bottomY, zBot + tz).texture(1f, scroll).color(1f, 0.88f, 0.42f, alpha);
            buf.vertex(mat, xTop + tx, topY,    zTop + tz).texture(1f, scroll + lenV).color(1f, 0.94f, 0.65f, alpha * 0.9f);
            buf.vertex(mat, xTop - tx, topY,    zTop - tz).texture(0f, scroll + lenV).color(1f, 0.94f, 0.65f, alpha * 0.9f);
        }
        BuiltBuffer built = buf.endNullable();
        if (built != null) BufferRenderer.drawWithGlobalProgram(built);
    }

    public static void drawOrbitingRibbons(Matrix4f mat, Identifier ribbonTex, int count,
                                           float centerY, float baseRadius, float heightSpan,
                                           float timeSec, float alpha) {
        if (count <= 0 || alpha <= 0.01f) return;
        RenderSystem.setShader(GameRenderer::getPositionTexColorProgram);
        RenderSystem.setShaderTexture(0, ribbonTex);
        BufferBuilder buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
        int segs = 14;
        for (int r = 0; r < count; r++) {
            float speed = (r % 2 == 0 ? 0.55f : -0.45f) + r * 0.05f;
            float startAng = timeSec * speed + r * (float) (Math.PI * 2.0 / count);
            float rOff = baseRadius * (0.85f + (r % 3) * 0.16f);
            float yBase = centerY + ((r % 4) - 1.5f) * (heightSpan * 0.22f);
            float hW = baseRadius * 0.045f;
            for (int s = 0; s < segs; s++) {
                float u0 = s / (float) segs;
                float u1 = (s + 1) / (float) segs;
                float a0 = startAng + u0 * 1.9f;
                float a1 = startAng + u1 * 1.9f;
                float y0 = yBase + (float) Math.sin(u0 * Math.PI * 2.0 + timeSec * 1.6f) * (heightSpan * 0.08f);
                float y1 = yBase + (float) Math.sin(u1 * Math.PI * 2.0 + timeSec * 1.6f) * (heightSpan * 0.08f);
                float x0 = (float) Math.cos(a0) * rOff, z0 = (float) Math.sin(a0) * rOff;
                float x1 = (float) Math.cos(a1) * rOff, z1 = (float) Math.sin(a1) * rOff;
                float segA = alpha * (float) Math.sin(u0 * Math.PI);
                buf.vertex(mat, x0, y0 - hW, z0).texture(u0, 0f).color(1f, 0.85f, 0.36f, segA);
                buf.vertex(mat, x1, y1 - hW, z1).texture(u1, 0f).color(1f, 0.85f, 0.36f, segA);
                buf.vertex(mat, x1, y1 + hW, z1).texture(u1, 1f).color(1f, 0.96f, 0.72f, segA);
                buf.vertex(mat, x0, y0 + hW, z0).texture(u0, 1f).color(1f, 0.96f, 0.72f, segA);
            }
        }
        BuiltBuffer built = buf.endNullable();
        if (built != null) BufferRenderer.drawWithGlobalProgram(built);
    }

    public static void drawOctagonalBarrierDome(Matrix4f mat, float radius, float alpha, float rotRad) {
        if (alpha <= 0.01f) return;
        RenderSystem.setShader(GameRenderer::getPositionColorProgram);
        BufferBuilder buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
        int sides = 8;
        int rings = 4;
        for (int r = 0; r < rings; r++) {
            float p0 = (float) ((r / (double) rings) * (Math.PI * 0.5));
            float p1 = (float) (((r + 1) / (double) rings) * (Math.PI * 0.5));
            float y0 = (float) Math.sin(p0) * radius;
            float y1 = (float) Math.sin(p1) * radius;
            float rad0 = (float) Math.cos(p0) * radius;
            float rad1 = (float) Math.cos(p1) * radius;
            for (int i = 0; i < sides; i++) {
                double a0 = rotRad + (i / (double) sides) * Math.PI * 2.0;
                double a1 = rotRad + ((i + 1) / (double) sides) * Math.PI * 2.0;
                float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
                float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
                float aBottom = alpha * (r == 0 ? 0.42f : 0.22f);
                float aTop = alpha * 0.14f;
                buf.vertex(mat, c0 * rad0, y0, s0 * rad0).color(1f, 0.80f, 0.26f, aBottom);
                buf.vertex(mat, c1 * rad0, y0, s1 * rad0).color(1f, 0.80f, 0.26f, aBottom);
                buf.vertex(mat, c1 * rad1, y1, s1 * rad1).color(0.84f, 0.62f, 1f, aTop);
                buf.vertex(mat, c0 * rad1, y1, s0 * rad1).color(0.84f, 0.62f, 1f, aTop);
            }
        }
        BuiltBuffer built = buf.endNullable();
        if (built != null) BufferRenderer.drawWithGlobalProgram(built);
    }
}
