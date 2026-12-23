package com.gammastudio.nineheavenspagoda.client.render;

import com.gammastudio.nineheavenspagoda.NineHeavensPagodaMod;
import com.gammastudio.nineheavenspagoda.client.cinematic.CinematicTimeline;
import com.gammastudio.nineheavenspagoda.config.ModConfig;
import com.gammastudio.nineheavenspagoda.network.ModPayloads;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.systems.VertexSorter;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Orchestrates the real-time colossal Nine Heavens Pagoda world rendering:
 * - Camera-relative scaled-space projection (near=0.5, far=16000) so 2,000-block height
 *   renders cleanly with zero clipping or coordinate float jitter.
 * - LOD 0 / LOD 1 / LOD 2 automatic selection based on distance & preset + FPS safeguard.
 * - 9 articulated orbiting golden celestial dragons.
 * - Glowing sealing formations, diagonal golden chains, colossal vertical beam, sky vortex.
 * - Lingering golden lotus petals for 10s after cinematic completion.
 * - Active Heavenly Barrier domes and Divine Suppression miniature pagodas.
 */
public final class PagodaWorldRenderer {
    private static final Identifier ATLAS = NineHeavensPagodaMod.id("textures/entity/pagoda_atlas.png");
    private static final Identifier ATLAS_GLOW = NineHeavensPagodaMod.id("textures/entity/pagoda_atlas_glowmask.png");
    private static final Identifier DRAGON_TEX = NineHeavensPagodaMod.id("textures/entity/celestial_dragon.png");
    private static final Identifier DRAGON_GLOW = NineHeavensPagodaMod.id("textures/entity/celestial_dragon_glowmask.png");
    private static final Identifier SEAL_OUTER = NineHeavensPagodaMod.id("textures/vfx/sealing_formation_outer.png");
    private static final Identifier SEAL_INNER = NineHeavensPagodaMod.id("textures/vfx/sealing_formation_inner.png");
    private static final Identifier SKY_VORTEX = NineHeavensPagodaMod.id("textures/vfx/sky_vortex.png");
    private static final Identifier CHAIN_TEX = NineHeavensPagodaMod.id("textures/vfx/chain_link.png");
    private static final Identifier BEAM_TEX = NineHeavensPagodaMod.id("textures/vfx/beam_core.png");
    private static final Identifier RIBBON_TEX = NineHeavensPagodaMod.id("textures/vfx/energy_ribbon.png");
    private static final Identifier PETAL_TEX = NineHeavensPagodaMod.id("textures/vfx/particle_petal.png");

    private static GeoModelMesh pagodaLod0;
    private static GeoModelMesh pagodaLod1;
    private static GeoModelMesh pagodaLod2;
    private static GeoModelMesh dragonMesh;

    private static final class ClientUltimate {
        final UUID casterUuid;
        final String dim;
        final Vec3d origin;
        final float yaw;
        final long seed;
        int ticks;
        int lingerTicks = 0; // extra 200 ticks (10s) of drifting golden petals!
        boolean ended = false;

        ClientUltimate(UUID casterUuid, String dim, Vec3d origin, float yaw, long seed, int ticks) {
            this.casterUuid = casterUuid;
            this.dim = dim;
            this.origin = origin;
            this.yaw = yaw;
            this.seed = seed;
            this.ticks = ticks;
        }
    }

    private static final class ClientSuppression {
        final Vec3d start, target;
        final int totalTicks;
        int age = 0;
        ClientSuppression(Vec3d s, Vec3d t, int total) { start = s; target = t; totalTicks = total; }
    }

    private static final class ClientBarrier {
        final Vec3d center;
        final float radius;
        final int totalTicks;
        int age = 0;
        ClientBarrier(Vec3d c, float r, int total) { center = c; radius = r; totalTicks = total; }
    }

    private static final class PetalParticle {
        float x, y, z, vx, vy, vz, size, rot;
        int age, life;
    }

    private static final Map<UUID, ClientUltimate> ULTIMATES = new ConcurrentHashMap<>();
    private static final List<ClientSuppression> SUPPRESSIONS = new ArrayList<>();
    private static final List<ClientBarrier> BARRIERS = new ArrayList<>();
    private static final List<PetalParticle> PETALS = new ArrayList<>();
    private static final Random RNG = new Random();

    // Auto FPS budget safeguard
    private static float smoothedFrameMs = 16.6f;
    private static long lastFrameNanos = 0L;

    private PagodaWorldRenderer() {}

    private static void ensureMeshesLoaded() {
        if (pagodaLod0 == null) {
            pagodaLod0 = GeoModelMesh.load(NineHeavensPagodaMod.id("geo/pagoda_lod0.geo.json"));
            pagodaLod1 = GeoModelMesh.load(NineHeavensPagodaMod.id("geo/pagoda_lod1.geo.json"));
            pagodaLod2 = GeoModelMesh.load(NineHeavensPagodaMod.id("geo/pagoda_lod2.geo.json"));
            dragonMesh = GeoModelMesh.load(NineHeavensPagodaMod.id("geo/celestial_dragon.geo.json"));
        }
    }

    public static void handleSyncPayload(ModPayloads.SyncUltimateStatePayload p) {
        if (p.stateCode() == 2 || p.stateCode() == 3 || p.stateCode() == 4) {
            ClientUltimate existing = ULTIMATES.get(p.casterUuid());
            if (existing != null) {
                existing.ended = true;
                existing.lingerTicks = 200; // 10 seconds lingering petals
            }
            return;
        }
        ULTIMATES.compute(p.casterUuid(), (k, cur) -> {
            if (cur == null || p.stateCode() == 0) {
                return new ClientUltimate(p.casterUuid(), p.dimensionId(),
                    new Vec3d(p.x(), p.y(), p.z()), p.casterYaw(), p.randomSeed(), p.elapsedTicks());
            }
            cur.ticks = p.elapsedTicks();
            cur.ended = false;
            return cur;
        });
    }

    public static void addSuppressionEffect(ModPayloads.SuppressionEffectPayload p) {
        SUPPRESSIONS.add(new ClientSuppression(
            new Vec3d(p.startX(), p.startY(), p.startZ()),
            new Vec3d(p.targetX(), p.targetY(), p.targetZ()),
            p.durationTicks()));
    }

    public static void addBarrierEffect(ModPayloads.BarrierEffectPayload p) {
        BARRIERS.add(new ClientBarrier(new Vec3d(p.x(), p.y(), p.z()), p.radius(), p.durationTicks()));
    }

    public static void clearAll() {
        ULTIMATES.clear();
        SUPPRESSIONS.clear();
        BARRIERS.clear();
        PETALS.clear();
    }

    public static void tick(MinecraftClient client) {
        if (client.isPaused() || client.world == null) return;
        int maxParticles = ModConfig.get().effectiveMaxParticles();

        Iterator<Map.Entry<UUID, ClientUltimate>> uIt = ULTIMATES.entrySet().iterator();
        while (uIt.hasNext()) {
            ClientUltimate u = uIt.next().getValue();
            if (!u.ended) {
                u.ticks++;
                float sec = u.ticks / 20.0f;
                if (sec > 38.0f && PETALS.size() < Math.min(maxParticles, 800)) {
                    spawnPetals(u.origin, 5, 22.0f);
                }
            } else {
                u.lingerTicks--;
                if (u.lingerTicks > 0 && PETALS.size() < Math.min(maxParticles, 600)) {
                    spawnPetals(u.origin, 2, 18.0f);
                }
                if (u.lingerTicks <= 0) uIt.remove();
            }
        }

        SUPPRESSIONS.removeIf(s -> ++s.age >= s.totalTicks);
        BARRIERS.removeIf(b -> ++b.age >= b.totalTicks);

        Iterator<PetalParticle> pIt = PETALS.iterator();
        while (pIt.hasNext()) {
            PetalParticle p = pIt.next();
            p.x += p.vx;
            p.y += p.vy;
            p.z += p.vz;
            p.rot += 0.06f;
            if (++p.age >= p.life) pIt.remove();
        }
    }

    private static void spawnPetals(Vec3d center, int count, float radius) {
        for (int i = 0; i < count; i++) {
            PetalParticle p = new PetalParticle();
            double a = RNG.nextDouble() * Math.PI * 2.0;
            double r = RNG.nextDouble() * radius;
            p.x = (float) (center.x + Math.cos(a) * r);
            p.y = (float) (center.y + 4.0 + RNG.nextDouble() * 16.0);
            p.z = (float) (center.z + Math.sin(a) * r);
            p.vx = (RNG.nextFloat() - 0.5f) * 0.08f;
            p.vy = -0.04f - RNG.nextFloat() * 0.05f;
            p.vz = (RNG.nextFloat() - 0.5f) * 0.08f;
            p.size = 0.22f + RNG.nextFloat() * 0.28f;
            p.rot = RNG.nextFloat() * 6.28f;
            p.life = 100 + RNG.nextInt(120);
            PETALS.add(p);
        }
    }

    public static void render(WorldRenderContext context) {
        if (ULTIMATES.isEmpty() && SUPPRESSIONS.isEmpty() && BARRIERS.isEmpty() && PETALS.isEmpty()) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null || context.camera() == null || context.matrixStack() == null) return;

        // Track smoothed frame time for automatic performance throttling
        long nowNanos = System.nanoTime();
        if (lastFrameNanos != 0L) {
            float dtMs = (nowNanos - lastFrameNanos) / 1_000_000.0f;
            smoothedFrameMs = smoothedFrameMs * 0.9f + Math.min(200f, dtMs) * 0.1f;
        }
        lastFrameNanos = nowNanos;

        ensureMeshesLoaded();
        Camera cam = context.camera();
        Vec3d camPos = cam.getPos();
        float tickDelta = context.tickCounter().getTickDelta(false);
        String curDim = client.world.getRegistryKey().getValue().toString();

        // Save projection matrix cleanly for Sodium/Iris safety
        Matrix4f savedProj = new Matrix4f(RenderSystem.getProjectionMatrix());
        float aspect = (float) client.getWindow().getFramebufferWidth()
            / Math.max(1f, client.getWindow().getFramebufferHeight());
        float fov = ModConfig.get().cinematicFov;
        Matrix4f colossalProj = new Matrix4f().perspective((float) Math.toRadians(fov), aspect, 0.5f, 16000.0f);

        RenderSystem.enableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        try {
            RenderSystem.setProjectionMatrix(colossalProj, VertexSorter.BY_Z);

            // Base camera-orientation matrix (world space shifted by -camPos for full precision!)
            Matrix4f view = new Matrix4f().rotation(cam.getRotation().conjugate(new Quaternionf()));

            for (ClientUltimate u : ULTIMATES.values()) {
                if (!u.dim.equals(curDim) || u.ended) continue;
                renderUltimate(view, camPos, u, tickDelta);
            }

            // Standard barriers, suppressions & lingering petals
            renderBarriers(view, camPos, tickDelta);
            renderSuppressions(view, camPos, tickDelta);
            renderPetals(view, camPos);
        } finally {
            RenderSystem.setProjectionMatrix(savedProj, VertexSorter.BY_Z);
            RenderSystem.defaultBlendFunc();
            RenderSystem.depthMask(true);
            RenderSystem.enableCull();
            RenderSystem.disableBlend();
            RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        }
    }

    private static void renderUltimate(Matrix4f view, Vec3d camPos, ClientUltimate u, float tickDelta) {
        ModConfig cfg = ModConfig.get();
        float brightness = cfg.effectBrightness;
        float sec = (u.ticks + tickDelta) / 20.0f;
        float heightBlocks = CinematicTimeline.getPagodaHeightBlocks(sec);
        double elev = CinematicTimeline.getPagodaBaseElevation(sec);

        // Model raw height is ~180 units -> 11.25 blocks at scale 1.0
        float scale = heightBlocks / 11.25f;

        Vec3d worldPos = u.origin.add(0, elev, 0);
        // Subtle lateral palm offset during Phase 1 close-up so it floats right above player's right palm
        if (sec < 5.0f) {
            double yr = Math.toRadians(u.yaw);
            Vec3d fwd = new Vec3d(-Math.sin(yr), 0, Math.cos(yr));
            Vec3d rgt = new Vec3d(-Math.cos(yr), 0, -Math.sin(yr));
            worldPos = u.origin.add(rgt.multiply(0.38)).add(fwd.multiply(0.45)).add(0, elev, 0);
        }

        double dist = camPos.distanceTo(worldPos);
        GeoModelMesh mesh = chooseLod(dist, heightBlocks, cfg);

        float relX = (float) (worldPos.x - camPos.x);
        float relY = (float) (worldPos.y - camPos.y);
        float relZ = (float) (worldPos.z - camPos.z);

        // 1. Draw Opaque Colossal Pagoda (writes depth)
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        Matrix4f pagodaMat = new Matrix4f(view).translate(relX, relY, relZ).scale(scale);
        float spin = sec * 0.08f;
        pagodaMat.rotateY(spin);

        float lotusUnfold = MathHelper.clamp((sec - 22.0f) / 3.0f, 0.0f, 1.0f);
        if (sec > 38.0f) lotusUnfold *= (1.0f - MathHelper.clamp((sec - 38.0f) / 5.0f, 0.0f, 1.0f));
        final float fLotus = lotusUnfold;

        GeoModelMesh.BoneAnimator anim = (boneName, m, rgba) -> {
            if (boneName.startsWith("floor_")) {
                int fl = parseTrailingInt(boneName);
                float a = CinematicTimeline.getFloorAssembly(fl, sec);
                if (a <= 0.01f) return false;
                m.scale(a);
                float ign = CinematicTimeline.getFloorIgnition(fl, sec);
                rgba[0] = Math.min(1.5f, 0.9f + ign * 0.35f * brightness);
                rgba[1] = Math.min(1.5f, 0.88f + ign * 0.28f * brightness);
                rgba[2] = Math.min(1.5f, 0.92f + ign * 0.20f * brightness);
            } else if (boneName.equals("foundation") || boneName.equals("bottom_lotus") || boneName.equals("sealing_core")) {
                float a = CinematicTimeline.easeOutBack(MathHelper.clamp(sec / 0.85f, 0f, 1f));
                if (a <= 0.01f) return false;
                m.scale(a);
            } else if (boneName.equals("celestial_crown")) {
                float a = CinematicTimeline.easeOutBack(MathHelper.clamp((sec - 3.2f) / 0.8f, 0f, 1f));
                if (a <= 0.01f) return false;
                m.scale(a);
            } else if (boneName.equals("floating_crystal")) {
                float a = CinematicTimeline.easeOutBack(MathHelper.clamp((sec - 3.7f) / 0.8f, 0f, 1f));
                if (a <= 0.01f) return false;
                m.translate(0f, (float) Math.sin(sec * 2.4f) * 0.14f, 0f).rotateY(sec * 1.4f).scale(a);
            } else if (boneName.equals("ring_inner")) {
                float a = MathHelper.clamp((sec - 3.8f) / 0.8f, 0f, 1f);
                if (a <= 0.01f) return false;
                m.rotateY(sec * 1.1f).scale(a);
            } else if (boneName.equals("ring_middle")) {
                float a = MathHelper.clamp((sec - 4.0f) / 0.8f, 0f, 1f);
                if (a <= 0.01f) return false;
                m.rotateY(-sec * 0.65f).scale(a);
            } else if (boneName.equals("ring_outer")) {
                float a = MathHelper.clamp((sec - 4.2f) / 0.8f, 0f, 1f);
                if (a <= 0.01f) return false;
                m.rotateY(sec * 0.35f).scale(a);
            } else if (boneName.startsWith("lotus_petal_")) {
                m.rotateX(-fLotus * 0.38f);
            } else if (boneName.startsWith("bells_")) {
                m.rotateZ((float) Math.sin(sec * 2.2f + parseTrailingInt(boneName)) * 0.045f);
            }
            return true;
        };

        mesh.render(pagodaMat, ATLAS, 1f, 1f, 1f, 1f, anim);

        // 2. Additive Emissive Glow Pass (windows, crystal, sealing core, energy rings)
        RenderSystem.depthMask(false);
        RenderSystem.blendFunc(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE);
        float emAlpha = Math.min(1f, (0.65f + (sec >= 22f && sec <= 38f ? 0.3f : 0f)) * brightness);
        mesh.render(pagodaMat, ATLAS_GLOW, 1f, 0.94f, 0.85f, emAlpha, anim);

        // 3. Additive Sealing Formations (Underfoot Phase 2 + Giant Landscape Phase 3-5)
        Matrix4f originMat = new Matrix4f(view).translate(
            (float) (u.origin.x - camPos.x), (float) (u.origin.y - camPos.y) + 0.12f, (float) (u.origin.z - camPos.z));

        if (sec >= 5.0f && sec <= 44.5f) {
            float formAlpha = MathHelper.clamp((sec - 5.0f) / 1.5f, 0f, 1f)
                * (sec > 38.0f ? (1f - MathHelper.clamp((sec - 38.0f) / 6.0f, 0f, 1f)) : 1f);
            float baseR = MathHelper.lerp(MathHelper.clamp((sec - 10.0f) / 12.0f, 0f, 1f), 4.5f, 190.0f);
            VfxPrimitives.drawHorizontalQuad(originMat, SEAL_OUTER, 0.08f, baseR, sec * 0.14f, 1f, 0.9f, 0.72f, formAlpha * 0.88f);
            VfxPrimitives.drawHorizontalQuad(originMat, SEAL_INNER, 0.25f, baseR * 0.45f, -sec * 0.28f, 1f, 0.84f, 0.56f, formAlpha * 0.78f);
        }

        // 4. Giant Sky Vortex above the top crystal (matching reference artwork!)
        if (sec >= 12.0f && sec <= 43.0f) {
            float vAlpha = MathHelper.clamp((sec - 12.0f) / 3.0f, 0f, 1f)
                * (sec > 38.0f ? (1f - MathHelper.clamp((sec - 38.0f) / 5.0f, 0f, 1f)) : 1f);
            float vortexY = heightBlocks + 35.0f;
            float vortexR = Math.max(25.0f, heightBlocks * 0.45f);
            VfxPrimitives.drawHorizontalQuad(
                new Matrix4f(view).translate(relX, relY, relZ),
                SKY_VORTEX, vortexY, vortexR, -sec * 0.22f, 0.86f, 0.65f, 1f, vAlpha * 0.82f);
        }

        // 5. Orbiting Golden Energy Ribbons around pagoda (Phase 3-5)
        if (sec >= 13.0f && sec <= 41.0f) {
            float ribA = MathHelper.clamp((sec - 13.0f) / 2.5f, 0f, 1f)
                * (sec > 37.5f ? (1f - MathHelper.clamp((sec - 37.5f) / 3.5f, 0f, 1f)) : 1f);
            int ribCount = cfg.graphicsPreset == ModConfig.GraphicsPreset.LOW ? 2 : 5;
            VfxPrimitives.drawOrbitingRibbons(new Matrix4f(view).translate(relX, relY, relZ),
                RIBBON_TEX, ribCount, heightBlocks * 0.42f, Math.max(4f, heightBlocks * 0.24f),
                heightBlocks * 0.7f, sec, ribA * 0.7f);
        }

        // 6. Nine Articulated Orbiting Golden Celestial Dragons (emerging from floors 1..9!)
        if (sec >= 22.0f && sec <= 42.5f && cfg.dragonDetail > 0) {
            int maxDragons = (cfg.dragonDetail == 1 || smoothedFrameMs > 35f) ? 5 : 9;
            float dragonAlpha = sec > 38.0f ? (1f - MathHelper.clamp((sec - 38.0f) / 4.0f, 0f, 1f)) : 1f;
            renderNineDragons(view, worldPos, camPos, heightBlocks, sec, maxDragons, dragonAlpha);
        }

        // 7. Phase 5: Diagonal Golden Sealing Chains & Colossal Vertical Sealing Beam!
        if (sec >= 34.5f && sec <= 40.0f) {
            float chainA = MathHelper.clamp((sec - 34.5f) / 0.8f, 0f, 1f)
                * (sec > 38.0f ? (1f - MathHelper.clamp((sec - 38.0f) / 2.0f, 0f, 1f)) : 1f);
            int chains = cfg.graphicsPreset == ModConfig.GraphicsPreset.LOW ? 12
                : (cfg.graphicsPreset == ModConfig.GraphicsPreset.MEDIUM ? 20 : 32);
            float topY = (float) elev + 4.0f;
            VfxPrimitives.drawChainBatch(originMat, CHAIN_TEX, chains,
                topY, Math.max(12f, heightBlocks * 0.14f), 0.2f, 145.0f, 1.8f, sec * 1.4f, chainA * 0.92f);

            // Colossal vertical golden-white sealing beam descending from underside lotus aperture!
            float beamProgress = MathHelper.clamp((sec - 35.8f) / 0.55f, 0f, 1f);
            if (beamProgress > 0.01f) {
                float beamFade = sec > 38.0f ? (1f - MathHelper.clamp((sec - 38.0f) / 2.0f, 0f, 1f)) : 1f;
                float rOuter = (14.0f + (float) Math.sin(sec * 16.0f) * 1.4f) * beamProgress;
                float yBot = topY * (1.0f - beamProgress);
                VfxPrimitives.drawVerticalBeamCylinder(originMat, BEAM_TEX, yBot, topY + 25f, rOuter * 0.55f, 16,
                    -sec * 3.0f, 1f, 0.98f, 0.85f, beamFade * 0.95f);
                VfxPrimitives.drawVerticalBeamCylinder(originMat, BEAM_TEX, yBot, topY + 25f, rOuter * 1.15f, 16,
                    -sec * 1.8f, 1f, 0.80f, 0.30f, beamFade * 0.65f);
            }
        }
    }

    private static void renderNineDragons(Matrix4f view, Vec3d pagodaPos, Vec3d camPos,
                                          float heightBlocks, float sec, int count, float alpha) {
        float relX = (float) (pagodaPos.x - camPos.x);
        float relY = (float) (pagodaPos.y - camPos.y);
        float relZ = (float) (pagodaPos.z - camPos.z);

        for (int i = 0; i < count; i++) {
            float emergeAt = 22.4f + i * 0.55f;
            if (sec < emergeAt) continue;
            float grow = MathHelper.clamp((sec - emergeAt) / 1.4f, 0f, 1f);
            float dir = (i % 2 == 0) ? 1.0f : -1.0f;
            float speed = (0.34f + i * 0.025f) * dir;
            float converge = sec >= 33.5f ? MathHelper.clamp((sec - 33.5f) / 3.0f, 0f, 1f) : 0f;

            float radius = MathHelper.lerp(converge, heightBlocks * (0.20f + (i % 3) * 0.07f), heightBlocks * 0.14f);
            float yOff = heightBlocks * (0.10f + (i / 9.0f) * 0.72f) + (float) Math.sin(sec * 1.2f + i) * 14.0f;
            float ang = sec * speed + i * (float) (Math.PI * 2.0 / 9.0);

            float dx = relX + (float) Math.cos(ang) * radius;
            float dy = relY + yOff;
            float dz = relZ + (float) Math.sin(ang) * radius;

            float dragonScale = Math.max(1.2f, heightBlocks * 0.0115f) * grow;
            Matrix4f dm = new Matrix4f(view).translate(dx, dy, dz)
                .rotateY(-ang + (dir > 0 ? 0f : (float) Math.PI))
                .rotateX((float) Math.sin(sec * 1.8f + i) * 0.18f)
                .scale(dragonScale);

            final int idx = i;
            GeoModelMesh.BoneAnimator dAnim = (boneName, m, rgba) -> {
                if (boneName.startsWith("body_")) {
                    int s = parseTrailingInt(boneName);
                    float phase = sec * 4.5f - s * 0.48f + idx;
                    m.rotateY((float) Math.sin(phase) * 0.16f).rotateX((float) Math.cos(phase) * 0.08f);
                } else if (boneName.startsWith("tail_")) {
                    int s = parseTrailingInt(boneName) + 12;
                    float phase = sec * 4.5f - s * 0.48f + idx;
                    m.rotateY((float) Math.sin(phase) * 0.24f);
                } else if (boneName.equals("jaw")) {
                    m.rotateX(0.18f + (float) Math.abs(Math.sin(sec * 2.4f + idx)) * 0.28f);
                }
                return true;
            };

            RenderSystem.defaultBlendFunc();
            dragonMesh.render(dm, DRAGON_TEX, 1f, 0.96f, 0.85f, alpha, dAnim);
            RenderSystem.blendFunc(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE);
            dragonMesh.render(dm, DRAGON_GLOW, 1f, 0.90f, 0.55f, alpha * 0.9f, dAnim);
        }
    }

    private static void renderBarriers(Matrix4f view, Vec3d camPos, float tickDelta) {
        if (BARRIERS.isEmpty()) return;
        RenderSystem.depthMask(false);
        RenderSystem.blendFunc(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE);
        for (ClientBarrier b : BARRIERS) {
            float t = b.age + tickDelta;
            float fadeIn = MathHelper.clamp(t / 12f, 0f, 1f);
            float fadeOut = MathHelper.clamp((b.totalTicks - t) / 20f, 0f, 1f);
            Matrix4f bm = new Matrix4f(view).translate(
                (float) (b.center.x - camPos.x), (float) (b.center.y - camPos.y), (float) (b.center.z - camPos.z));
            VfxPrimitives.drawOctagonalBarrierDome(bm, b.radius, fadeIn * fadeOut * 0.9f, t * 0.025f);
            VfxPrimitives.drawHorizontalQuad(bm, SEAL_INNER, 0.06f, b.radius * 1.05f, -t * 0.03f, 1f, 0.85f, 0.42f, fadeIn * fadeOut * 0.72f);
        }
    }

    private static void renderSuppressions(Matrix4f view, Vec3d camPos, float tickDelta) {
        if (SUPPRESSIONS.isEmpty()) return;
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        for (ClientSuppression s : SUPPRESSIONS) {
            float t = (s.age + tickDelta) / s.totalTicks;
            if (t <= 0.5f) {
                // Arcing miniature pagoda ascending above target then slamming down!
                float u = t / 0.5f;
                Vec3d p = s.start.lerp(s.target, u).add(0, Math.sin(u * Math.PI) * 9.0 + (1f - u) * 1.0, 0);
                float sc = MathHelper.lerp(u, 0.06f, 0.45f);
                Matrix4f sm = new Matrix4f(view).translate(
                    (float) (p.x - camPos.x), (float) (p.y - camPos.y), (float) (p.z - camPos.z)).scale(sc);
                pagodaLod2.render(sm, ATLAS, 1f, 0.95f, 0.8f, 1f, null);
            } else {
                // Impact shockwave golden sealing ring
                float u = (t - 0.5f) / 0.5f;
                Matrix4f im = new Matrix4f(view).translate(
                    (float) (s.target.x - camPos.x), (float) (s.target.y - camPos.y) + 0.1f, (float) (s.target.z - camPos.z));
                RenderSystem.depthMask(false);
                RenderSystem.blendFunc(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE);
                VfxPrimitives.drawHorizontalQuad(im, SEAL_OUTER, 0.05f, 2.0f + u * 8.0f, u * 1.5f, 1f, 0.85f, 0.35f, (1f - u) * 0.9f);
                RenderSystem.depthMask(true);
                RenderSystem.defaultBlendFunc();
            }
        }
    }

    private static void renderPetals(Matrix4f view, Vec3d camPos) {
        if (PETALS.isEmpty()) return;
        RenderSystem.depthMask(false);
        RenderSystem.blendFunc(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE);
        RenderSystem.setShader(GameRenderer::getPositionTexColorProgram);
        RenderSystem.setShaderTexture(0, PETAL_TEX);
        BufferBuilder buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
        for (PetalParticle p : PETALS) {
            float alpha = Math.min(1f, (1f - p.age / (float) p.life) * 0.9f);
            float rx = p.x - (float) camPos.x;
            float ry = p.y - (float) camPos.y;
            float rz = p.z - (float) camPos.z;
            float c = (float) Math.cos(p.rot) * p.size;
            float s = (float) Math.sin(p.rot) * p.size;
            buf.vertex(view, rx - c, ry - s, rz).texture(0f, 0f).color(1f, 0.92f, 0.65f, alpha);
            buf.vertex(view, rx + c, ry - s, rz).texture(1f, 0f).color(1f, 0.92f, 0.65f, alpha);
            buf.vertex(view, rx + c, ry + s, rz).texture(1f, 1f).color(1f, 0.96f, 0.82f, alpha);
            buf.vertex(view, rx - c, ry + s, rz).texture(0f, 1f).color(1f, 0.96f, 0.82f, alpha);
        }
        BuiltBuffer built = buf.endNullable();
        if (built != null) BufferRenderer.drawWithGlobalProgram(built);
    }

    private static GeoModelMesh chooseLod(double distance, float heightBlocks, ModConfig cfg) {
        if (cfg.graphicsPreset == ModConfig.GraphicsPreset.LOW || smoothedFrameMs > 42f) {
            return pagodaLod2;
        }
        if (cfg.graphicsPreset == ModConfig.GraphicsPreset.MEDIUM || distance > 900.0) {
            return heightBlocks > 1200f && distance > 1400.0 ? pagodaLod2 : pagodaLod1;
        }
        if (distance > 650.0) return pagodaLod1;
        return pagodaLod0;
    }

    private static int parseTrailingInt(String s) {
        int idx = s.lastIndexOf('_');
        if (idx < 0 || idx + 1 >= s.length()) return 1;
        try {
            return Integer.parseInt(s.substring(idx + 1));
        } catch (NumberFormatException e) {
            return 1;
        }
    }
}
