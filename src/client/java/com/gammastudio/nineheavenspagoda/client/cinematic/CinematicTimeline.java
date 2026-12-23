package com.gammastudio.nineheavenspagoda.client.cinematic;

import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * Pure mathematical choreography matching Sections 7-12 of the specification:
 * exact 45.0s timeline, continuous exponential height scaling (0.35 -> 2000 -> 0.35 blocks),
 * camera placement, FOV curve, and shake envelope.
 */
public final class CinematicTimeline {
    public static final float TOTAL_SECONDS = 45.0f;

    // Exact height progression keyframes (seconds, height in blocks)
    private static final float[] SCALE_TIMES = {
        0.0f, 5.0f, 7.0f, 9.0f, 10.0f, 12.0f,
        13.0f, 14.0f, 15.0f, 16.0f, 17.0f, 18.0f, 19.0f, 20.0f, 21.0f, 22.0f,
        38.0f,
        39.0f, 40.0f, 41.0f, 42.0f, 43.0f, 44.0f, 45.0f
    };

    private static final float[] SCALE_HEIGHTS = {
        0.35f, 0.35f, 0.50f, 1.0f, 2.0f, 5.0f,
        10.0f, 20.0f, 40.0f, 80.0f, 150.0f, 300.0f, 500.0f, 900.0f, 1400.0f, 2000.0f,
        2000.0f,
        1200.0f, 600.0f, 250.0f, 60.0f, 8.0f, 1.0f, 0.35f
    };

    public record CameraShot(Vec3d pos, Vec3d lookAt, float fovOffset, float shake) {}

    private CinematicTimeline() {}

    /**
     * Smooth log-space exponential interpolation so the pagoda maintains continuous,
     * majestic motion with zero scale jumps across all 45 seconds.
     */
    public static float getPagodaHeightBlocks(float seconds) {
        if (seconds <= 0.0f) return 0.35f;
        if (seconds >= 45.0f) return 0.35f;
        for (int i = 0; i < SCALE_TIMES.length - 1; i++) {
            float t0 = SCALE_TIMES[i];
            float t1 = SCALE_TIMES[i + 1];
            if (seconds >= t0 && seconds <= t1) {
                float u = (seconds - t0) / Math.max(0.0001f, t1 - t0);
                float eased = smootherStep(u);
                float h0 = SCALE_HEIGHTS[i];
                float h1 = SCALE_HEIGHTS[i + 1];
                // Log-space blend gives true smooth exponential expansion
                double logH = Math.log(h0) + (Math.log(h1) - Math.log(h0)) * eased;
                return (float) Math.exp(logH);
            }
        }
        return 2000.0f;
    }

    /**
     * World-space center Y offset of the pagoda base above the player's feet.
     */
    public static double getPagodaBaseElevation(float seconds) {
        if (seconds < 9.0f) {
            // Rides accurately above the player's extended/raised right palm
            float raiseU = MathHelper.clamp((seconds - 5.0f) / 4.0f, 0.0f, 1.0f);
            return 1.38 + smootherStep(raiseU) * 1.15;
        }
        if (seconds < 22.0f) {
            float u = (seconds - 9.0f) / 13.0f;
            return 2.53 + Math.pow(u, 2.2) * 140.0;
        }
        if (seconds <= 38.0f) {
            return 142.53 + Math.sin((seconds - 22.0f) * 0.5) * 1.8;
        }
        float d = MathHelper.clamp((seconds - 38.0f) / 7.0f, 0.0f, 1.0f);
        return MathHelper.lerp(smootherStep(d), 142.53, 1.38);
    }

    /**
     * Returns assembly progress [0..1] for each floor (1..9) during Phase 1 bottom-to-top materialization.
     */
    public static float getFloorAssembly(int floorIndex, float seconds) {
        if (seconds >= 5.0f) return 1.0f;
        float start = 0.65f + (floorIndex - 1) * 0.30f;
        return easeOutBack(MathHelper.clamp((seconds - start) / 0.48f, 0.0f, 1.0f));
    }

    /**
     * Returns Phase 4 sequential floor ignition glow factor [0..1] (lowest -> highest).
     */
    public static float getFloorIgnition(int floorIndex, float seconds) {
        if (seconds < 22.0f) return 0.35f + 0.15f * MathHelper.clamp(seconds / 5.0f, 0.0f, 1.0f);
        float activateAt = 22.2f + (floorIndex - 1) * 0.72f;
        if (seconds < activateAt) return 0.45f;
        float pulse = MathHelper.clamp((seconds - activateAt) / 0.65f, 0.0f, 1.0f);
        if (seconds > 38.0f) {
            float fade = 1.0f - MathHelper.clamp((seconds - 38.0f) / 6.5f, 0.0f, 1.0f);
            return 0.55f + 0.45f * fade;
        }
        return 0.75f + (1.0f - pulse) * 0.65f + 0.25f * pulse;
    }

    /**
     * Computes exact camera shot relative to activation origin and caster facing yaw.
     */
    public static CameraShot computeCameraShot(Vec3d origin, float yawDeg, float seconds, float baseFov) {
        double yawRad = Math.toRadians(yawDeg);
        Vec3d forward = new Vec3d(-Math.sin(yawRad), 0, Math.cos(yawRad));
        Vec3d right = new Vec3d(-Math.cos(yawRad), 0, -Math.sin(yawRad));
        Vec3d chest = origin.add(0, 1.38, 0);
        Vec3d palm = origin.add(right.multiply(0.38)).add(forward.multiply(0.45)).add(0, 1.48, 0);

        if (seconds < 5.0f) {
            // Phase 1: shoulder -> cinematic front three-quarter close-up on tiny pagoda
            float u = smootherStep(seconds / 5.0f);
            Vec3d startCam = chest.subtract(forward.multiply(1.8)).add(right.multiply(1.1)).add(0, 0.5, 0);
            Vec3d endCam = chest.add(forward.multiply(1.85)).add(right.multiply(1.25)).add(0, 0.25, 0);
            Vec3d pos = startCam.lerp(endCam, u);
            Vec3d look = chest.lerp(palm, smootherStep(MathHelper.clamp((seconds - 1.5f) / 3.0f, 0, 1)));
            return new CameraShot(pos, look, -8.0f * u, 0.0f);
        } else if (seconds < 12.0f) {
            // Phase 2: dramatic low-angle as arm rises to heavens
            float u = smootherStep((seconds - 5.0f) / 7.0f);
            Vec3d startCam = chest.add(forward.multiply(1.85)).add(right.multiply(1.25)).add(0, 0.25, 0);
            Vec3d endCam = origin.add(forward.multiply(4.8)).add(right.multiply(2.1)).add(0, 0.65, 0);
            Vec3d pos = startCam.lerp(endCam, u);
            double elev = getPagodaBaseElevation(seconds);
            Vec3d look = origin.add(0, Math.min(elev + 1.5, 6.5), 0);
            return new CameraShot(pos, look, MathHelper.lerp(u, -8.0f, 4.0f), 0.08f * u);
        } else if (seconds < 22.0f) {
            // Phase 3: orbit behind player -> pull back -> extreme low-angle colossal underside reveal
            float u = (seconds - 12.0f) / 10.0f;
            float elev = (float) getPagodaBaseElevation(seconds);
            float h = getPagodaHeightBlocks(seconds);
            double dist = MathHelper.lerp(smootherStep(u), 5.0, 26.0);
            double orbitAng = MathHelper.lerp(smootherStep(MathHelper.clamp(u / 0.45f, 0, 1)), 0.4, Math.PI);
            double cx = -Math.sin(yawRad + orbitAng) * dist;
            double cz =  Math.cos(yawRad + orbitAng) * dist;
            double cy = MathHelper.lerp(smootherStep(u), 1.4, 2.6);
            Vec3d pos = origin.add(cx, cy, cz);
            Vec3d look = origin.add(0, Math.min(elev + h * 0.22, 320.0), 0);
            float shake = 0.08f + u * 0.26f;
            return new CameraShot(pos, look, MathHelper.lerp(u, 4.0f, 16.0f), shake);
        } else if (seconds < 30.0f) {
            // Phase 4: majestic wide orbit beneath suspended 2,000-block pagoda & 9 dragons
            float u = (seconds - 22.0f) / 8.0f;
            double ang = yawRad + Math.PI + u * 1.15;
            double dist = 30.0 + Math.sin(u * Math.PI) * 8.0;
            Vec3d pos = origin.add(-Math.sin(ang) * dist, 5.5 + u * 6.0, Math.cos(ang) * dist);
            Vec3d look = origin.add(0, 195.0, 0);
            return new CameraShot(pos, look, 14.0f, 0.22f);
        } else if (seconds < 38.0f) {
            // Phase 5: calm close-up of caster (30..34.8s) -> explosive wide pull-back for beam seal ("ผนึก!")
            if (seconds < 35.0f) {
                float u = smootherStep((seconds - 30.0f) / 5.0f);
                Vec3d closePos = chest.add(forward.multiply(2.1)).add(right.multiply(0.85)).add(0, 0.15, 0);
                Vec3d pos = closePos.add(forward.multiply(u * 0.35));
                return new CameraShot(pos, chest.add(0, 0.25, 0), -10.0f, 0.02f);
            } else {
                float u = smootherStep((seconds - 35.0f) / 3.0f);
                Vec3d startCam = chest.add(forward.multiply(2.45)).add(right.multiply(0.85)).add(0, 0.15, 0);
                Vec3d wideCam = origin.subtract(forward.multiply(36.0)).add(right.multiply(12.0)).add(0, 7.5, 0);
                Vec3d pos = startCam.lerp(wideCam, u);
                Vec3d look = origin.add(0, MathHelper.lerp(u, 1.5, 130.0), 0);
                float impactShake = seconds >= 36.2f ? (float) Math.exp(-(seconds - 36.2f) * 1.4) * 1.2f : 0.35f;
                return new CameraShot(pos, look, MathHelper.lerp(u, -8.0f, 18.0f), impactShake);
            }
        } else {
            // Phase 6: follow descending pagoda gently back toward player's shoulder
            float u = smootherStep((seconds - 38.0f) / 7.0f);
            Vec3d startCam = origin.subtract(forward.multiply(36.0)).add(right.multiply(12.0)).add(0, 7.5, 0);
            Vec3d endCam = chest.subtract(forward.multiply(3.2)).add(right.multiply(0.6)).add(0, 0.7, 0);
            Vec3d pos = startCam.lerp(endCam, u);
            double elev = getPagodaBaseElevation(seconds);
            Vec3d look = origin.add(0, MathHelper.lerp(u, Math.min(elev + 80.0, 180.0), 1.5), 0);
            return new CameraShot(pos, look, MathHelper.lerp(u, 18.0f, 0.0f), (1.0f - u) * 0.12f);
        }
    }

    public static float smootherStep(float x) {
        x = MathHelper.clamp(x, 0.0f, 1.0f);
        return x * x * x * (x * (x * 6.0f - 15.0f) + 10.0f);
    }

    public static float easeOutBack(float x) {
        x = MathHelper.clamp(x, 0.0f, 1.0f);
        float c1 = 1.70158f;
        float c3 = c1 + 1.0f;
        return (float) (1.0 + c3 * Math.pow(x - 1.0, 3) + c1 * Math.pow(x - 1.0, 2));
    }
}
