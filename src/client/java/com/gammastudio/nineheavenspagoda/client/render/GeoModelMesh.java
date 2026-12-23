package com.gammastudio.nineheavenspagoda.client.render;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.resource.Resource;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.io.BufferedReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Cached Bedrock/GeckoLib .geo.json mesh loader and hierarchical bone renderer
 * designed specifically for extreme colossal scaling (0.35 -> 2,000+ blocks),
 * per-floor assembly/ignition, bottom lotus unfolding, and zero per-frame mesh allocation.
 */
public final class GeoModelMesh {
    public interface BoneAnimator {
        /**
         * @return false to skip drawing this bone and its children (e.g., before assembly).
         */
        boolean apply(String boneName, Matrix4f localTransform, float[] rgbaMultiplier);
    }

    private static final class Quad {
        final float[] x = new float[4], y = new float[4], z = new float[4];
        final float[] u = new float[4], v = new float[4];
        final float shade;

        Quad(float[][] p, float u0, float v0, float u1, float v1, float shade) {
            for (int i = 0; i < 4; i++) {
                this.x[i] = p[i][0];
                this.y[i] = p[i][1];
                this.z[i] = p[i][2];
            }
            this.u[0] = u0; this.v[0] = v0;
            this.u[1] = u1; this.v[1] = v0;
            this.u[2] = u1; this.v[2] = v1;
            this.u[3] = u0; this.v[3] = v1;
            this.shade = shade;
        }
    }

    private static final class BoneNode {
        final String name;
        final float pivotX, pivotY, pivotZ;
        final List<Quad> quads = new ArrayList<>();
        final List<BoneNode> children = new ArrayList<>();

        BoneNode(String name, float px, float py, float pz) {
            this.name = name;
            this.pivotX = px;
            this.pivotY = py;
            this.pivotZ = pz;
        }
    }

    private final List<BoneNode> roots = new ArrayList<>();
    private final float texW, texH;
    private final int totalCuboids;

    // Reusable scratch objects (single-threaded render pass only)
    private static final Matrix4f SCRATCH_MAT = new Matrix4f();
    private static final float[] SCRATCH_RGBA = new float[4];

    private GeoModelMesh(List<BoneNode> roots, float texW, float texH, int totalCuboids) {
        this.roots.addAll(roots);
        this.texW = texW;
        this.texH = texH;
        this.totalCuboids = totalCuboids;
    }

    public int getTotalCuboids() {
        return totalCuboids;
    }

    public static GeoModelMesh load(Identifier geoId) {
        Optional<Resource> res = MinecraftClient.getInstance().getResourceManager().getResource(geoId);
        if (res.isEmpty()) {
            return new GeoModelMesh(List.of(), 1024f, 1024f, 0);
        }
        try (BufferedReader reader = res.get().getReader()) {
            JsonObject rootObj = JsonParser.parseReader(reader).getAsJsonObject();
            JsonObject geom = rootObj.getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
            JsonObject desc = geom.getAsJsonObject("description");
            float tw = desc.get("texture_width").getAsFloat();
            float th = desc.get("texture_height").getAsFloat();

            JsonArray bonesArr = geom.getAsJsonArray("bones");
            Map<String, BoneNode> byName = new HashMap<>();
            Map<String, String> parentMap = new HashMap<>();
            int cuboids = 0;

            for (JsonElement el : bonesArr) {
                JsonObject b = el.getAsJsonObject();
                String name = b.get("name").getAsString();
                JsonArray piv = b.getAsJsonArray("pivot");
                float px = piv.get(0).getAsFloat() / 16.0f;
                float py = piv.get(1).getAsFloat() / 16.0f;
                float pz = piv.get(2).getAsFloat() / 16.0f;
                BoneNode node = new BoneNode(name, px, py, pz);

                if (b.has("parent")) {
                    parentMap.put(name, b.get("parent").getAsString());
                }
                if (b.has("cubes")) {
                    for (JsonElement cel : b.getAsJsonArray("cubes")) {
                        addCubeQuads(node, cel.getAsJsonObject(), tw, th);
                        cuboids++;
                    }
                }
                byName.put(name, node);
            }

            List<BoneNode> roots = new ArrayList<>();
            for (BoneNode node : byName.values()) {
                String pName = parentMap.get(node.name);
                if (pName != null && byName.containsKey(pName)) {
                    byName.get(pName).children.add(node);
                } else {
                    roots.add(node);
                }
            }
            return new GeoModelMesh(roots, tw, th, cuboids);
        } catch (Exception ex) {
            return new GeoModelMesh(List.of(), 1024f, 1024f, 0);
        }
    }

    private static void addCubeQuads(BoneNode node, JsonObject cube, float tw, float th) {
        JsonArray orig = cube.getAsJsonArray("origin");
        JsonArray sz = cube.getAsJsonArray("size");
        float x0 = orig.get(0).getAsFloat() / 16.0f;
        float y0 = orig.get(1).getAsFloat() / 16.0f;
        float z0 = orig.get(2).getAsFloat() / 16.0f;
        float x1 = x0 + sz.get(0).getAsFloat() / 16.0f;
        float y1 = y0 + sz.get(1).getAsFloat() / 16.0f;
        float z1 = z0 + sz.get(2).getAsFloat() / 16.0f;

        Vector3f[] c = {
            new Vector3f(x0, y0, z0), // 0
            new Vector3f(x1, y0, z0), // 1
            new Vector3f(x1, y1, z0), // 2
            new Vector3f(x0, y1, z0), // 3
            new Vector3f(x0, y0, z1), // 4
            new Vector3f(x1, y0, z1), // 5
            new Vector3f(x1, y1, z1), // 6
            new Vector3f(x0, y1, z1)  // 7
        };

        if (cube.has("rotation")) {
            JsonArray rot = cube.getAsJsonArray("rotation");
            float rx = (float) Math.toRadians(rot.get(0).getAsFloat());
            float ry = (float) Math.toRadians(rot.get(1).getAsFloat());
            float rz = (float) Math.toRadians(rot.get(2).getAsFloat());
            float px = node.pivotX, py = node.pivotY, pz = node.pivotZ;
            if (cube.has("pivot")) {
                JsonArray pv = cube.getAsJsonArray("pivot");
                px = pv.get(0).getAsFloat() / 16.0f;
                py = pv.get(1).getAsFloat() / 16.0f;
                pz = pv.get(2).getAsFloat() / 16.0f;
            }
            Quaternionf q = new Quaternionf().rotationZYX(rz, ry, rx);
            for (Vector3f v : c) {
                v.sub(px, py, pz).rotate(q).add(px, py, pz);
            }
        }

        JsonObject uvObj = cube.getAsJsonObject("uv");
        emitFace(node, uvObj, "north", c[3], c[2], c[1], c[0], tw, th, 0.90f);
        emitFace(node, uvObj, "south", c[6], c[7], c[4], c[5], tw, th, 0.86f);
        emitFace(node, uvObj, "east",  c[2], c[6], c[5], c[1], tw, th, 0.78f);
        emitFace(node, uvObj, "west",  c[7], c[3], c[0], c[4], tw, th, 0.78f);
        emitFace(node, uvObj, "up",    c[7], c[6], c[2], c[3], tw, th, 1.00f);
        emitFace(node, uvObj, "down",  c[0], c[1], c[5], c[4], tw, th, 0.72f);
    }

    private static void emitFace(BoneNode node, JsonObject uvObj, String face,
                                 Vector3f a, Vector3f b, Vector3f c, Vector3f d,
                                 float tw, float th, float shade) {
        if (!uvObj.has(face)) return;
        JsonObject f = uvObj.getAsJsonObject(face);
        JsonArray uv = f.getAsJsonArray("uv");
        JsonArray sz = f.getAsJsonArray("uv_size");
        float u0 = uv.get(0).getAsFloat() / tw;
        float v0 = uv.get(1).getAsFloat() / th;
        float u1 = (uv.get(0).getAsFloat() + sz.get(0).getAsFloat()) / tw;
        float v1 = (uv.get(1).getAsFloat() + sz.get(1).getAsFloat()) / th;
        float[][] pts = {
            {a.x, a.y, a.z}, {b.x, b.y, b.z}, {c.x, c.y, c.z}, {d.x, d.y, d.z}
        };
        node.quads.add(new Quad(pts, u0, v0, u1, v1, shade));
    }

    public void render(Matrix4f baseTransform, Identifier texture, float r, float g, float b, float a,
                       BoneAnimator animator) {
        if (roots.isEmpty()) return;
        RenderSystem.setShader(GameRenderer::getPositionTexColorProgram);
        RenderSystem.setShaderTexture(0, texture);

        BufferBuilder buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
        for (BoneNode root : roots) {
            renderBone(root, baseTransform, buf, r, g, b, a, animator);
        }
        BuiltBuffer built = buf.endNullable();
        if (built != null) {
            BufferRenderer.drawWithGlobalProgram(built);
        }
    }

    private void renderBone(BoneNode bone, Matrix4f parentMat, BufferBuilder buf,
                            float pr, float pg, float pb, float pa, BoneAnimator animator) {
        Matrix4f local = new Matrix4f(parentMat);
        float br = pr, bg = pg, bb = pb, ba = pa;
        if (animator != null) {
            SCRATCH_MAT.identity();
            SCRATCH_RGBA[0] = 1f; SCRATCH_RGBA[1] = 1f; SCRATCH_RGBA[2] = 1f; SCRATCH_RGBA[3] = 1f;
            boolean visible = animator.apply(bone.name, SCRATCH_MAT, SCRATCH_RGBA);
            if (!visible) return;
            local.translate(bone.pivotX, bone.pivotY, bone.pivotZ);
            local.mul(SCRATCH_MAT);
            local.translate(-bone.pivotX, -bone.pivotY, -bone.pivotZ);
            br *= SCRATCH_RGBA[0]; bg *= SCRATCH_RGBA[1]; bb *= SCRATCH_RGBA[2]; ba *= SCRATCH_RGBA[3];
        }

        if (!bone.quads.isEmpty() && ba > 0.01f) {
            int alpha = Math.max(0, Math.min(255, Math.round(ba * 255f)));
            for (Quad q : bone.quads) {
                int red = Math.max(0, Math.min(255, Math.round(br * q.shade * 255f)));
                int grn = Math.max(0, Math.min(255, Math.round(bg * q.shade * 255f)));
                int blu = Math.max(0, Math.min(255, Math.round(bb * q.shade * 255f)));
                for (int i = 0; i < 4; i++) {
                    buf.vertex(local, q.x[i], q.y[i], q.z[i]).texture(q.u[i], q.v[i]).color(red, grn, blu, alpha);
                }
            }
        }

        for (BoneNode child : bone.children) {
            renderBone(child, local, buf, br, bg, bb, ba, animator);
        }
    }
}
