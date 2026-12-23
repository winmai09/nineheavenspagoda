package com.gammastudio.nineheavenspagoda.client.cinematic;

import com.gammastudio.nineheavenspagoda.client.audio.CinematicAudioDirector;
import com.gammastudio.nineheavenspagoda.config.ModConfig;
import com.gammastudio.nineheavenspagoda.network.ModPayloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

import java.util.UUID;

/**
 * Manages the local player's cinematic camera lock, HUD hiding, Hold-ESC skip timer,
 * and fail-safe recovery. Only the caster receives forced camera control.
 */
public final class CinematicCameraController {
    private static boolean active = false;
    private static UUID activeCaster = null;
    private static Vec3d origin = Vec3d.ZERO;
    private static float casterYaw = 0.0f;
    private static int elapsedTicks = 0;
    private static float lastTickDelta = 0.0f;
    private static float escHoldSeconds = 0.0f;
    private static boolean skipSent = false;

    private static CinematicTimeline.CameraShot currentShot = null;

    private CinematicCameraController() {}

    public static boolean isActive() {
        return active && !ModConfig.get().disableForcedCamera;
    }

    public static boolean isCameraLocked() {
        return isActive();
    }

    public static boolean isInputLocked() {
        return active;
    }

    public static boolean shouldHideHud() {
        return isActive();
    }

    public static float getEscSkipProgress() {
        return Math.min(1.0f, escHoldSeconds / 1.0f);
    }

    public static float getElapsedSeconds() {
        return (elapsedTicks + lastTickDelta) / 20.0f;
    }

    public static CinematicTimeline.CameraShot getCurrentShot(float tickDelta) {
        lastTickDelta = tickDelta;
        if (!active) return null;
        float sec = (elapsedTicks + tickDelta) / 20.0f;
        currentShot = CinematicTimeline.computeCameraShot(origin, casterYaw, sec, ModConfig.get().cinematicFov);
        return currentShot;
    }

    public static void handleSyncPayload(MinecraftClient client, ModPayloads.SyncUltimateStatePayload payload) {
        if (client.player == null) return;
        boolean isSelf = payload.casterUuid().equals(client.player.getUuid());

        if (payload.stateCode() == 2 || payload.stateCode() == 3 || payload.stateCode() == 4) {
            CinematicPoseHelper.remove(payload.casterUuid());
            if (isSelf) {
                forceReset();
            }
            return;
        }

        CinematicPoseHelper.update(payload.casterUuid(), payload.elapsedTicks() / 20.0f);

        if (isSelf) {
            if (!active || payload.stateCode() == 0) {
                active = true;
                activeCaster = payload.casterUuid();
                escHoldSeconds = 0.0f;
                skipSent = false;
                if (payload.stateCode() == 0) {
                    CinematicAudioDirector.reset();
                }
            }
            origin = new Vec3d(payload.x(), payload.y(), payload.z());
            casterYaw = payload.casterYaw();
            elapsedTicks = payload.elapsedTicks();
        }
    }

    public static void tick(MinecraftClient client) {
        if (!active) return;
        if (client.player == null || client.world == null || client.isPaused()) {
            return;
        }

        elapsedTicks++;
        float seconds = elapsedTicks / 20.0f;
        if (activeCaster != null) {
            CinematicPoseHelper.update(activeCaster, seconds);
        }
        CinematicAudioDirector.update(client, origin, seconds);

        // Hold ESC for 1.0 second to skip safely
        if (ModConfig.get().allowSkipCinematic && client.getWindow() != null) {
            long handle = client.getWindow().getHandle();
            boolean escDown = InputUtil.isKeyPressed(handle, GLFW.GLFW_KEY_ESCAPE);
            if (escDown) {
                escHoldSeconds += 0.05f;
                if (escHoldSeconds >= 1.0f && !skipSent) {
                    skipSent = true;
                    ClientPlayNetworking.send(new ModPayloads.SkipCinematicPayload());
                }
            } else {
                escHoldSeconds = Math.max(0.0f, escHoldSeconds - 0.1f);
            }
        }

        if (elapsedTicks >= 910) {
            // Failsafe automatic unlock if completion packet was dropped
            forceReset();
        }
    }

    public static void forceReset() {
        if (activeCaster != null) {
            CinematicPoseHelper.remove(activeCaster);
        }
        active = false;
        activeCaster = null;
        currentShot = null;
        escHoldSeconds = 0.0f;
        skipSent = false;
        CinematicAudioDirector.reset();
    }
}
