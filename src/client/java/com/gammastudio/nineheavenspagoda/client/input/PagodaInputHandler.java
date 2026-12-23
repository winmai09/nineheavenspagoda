package com.gammastudio.nineheavenspagoda.client.input;

import com.gammastudio.nineheavenspagoda.client.cinematic.CinematicCameraController;
import com.gammastudio.nineheavenspagoda.network.ModPayloads;
import com.gammastudio.nineheavenspagoda.util.PagodaData;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.hit.EntityHitResult;
import org.lwjgl.glfw.GLFW;

/**
 * Handles Left Ctrl + LMB + RMB chord detection with 200ms tolerance,
 * preventing accidental normal attack/barrier activation during ultimate activation.
 */
public final class PagodaInputHandler {
    private static final long CHORD_WINDOW_MS = 200L;

    private static boolean prevLmb = false;
    private static boolean prevRmb = false;
    private static long lastLmbDownMs = -10_000L;
    private static long lastRmbDownMs = -10_000L;
    private static boolean ultFiredThisChord = false;

    private PagodaInputHandler() {}

    public static void tick(MinecraftClient client) {
        if (client.player == null || client.currentScreen != null || client.getWindow() == null) {
            prevLmb = false;
            prevRmb = false;
            return;
        }
        if (CinematicCameraController.isInputLocked()) {
            return;
        }
        if (PagodaData.findHeldPagoda(client.player).isEmpty()) {
            prevLmb = false;
            prevRmb = false;
            return;
        }

        long win = client.getWindow().getHandle();
        boolean ctrl = InputUtil.isKeyPressed(win, GLFW.GLFW_KEY_LEFT_CONTROL);
        boolean lmb = GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean rmb = GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
        long now = System.currentTimeMillis();

        boolean lmbEdge = lmb && !prevLmb;
        boolean rmbEdge = rmb && !prevRmb;

        if (ctrl) {
            // Drain normal queued clicks so holding CTRL never fires normal abilities
            while (client.options.attackKey.wasPressed()) {}
            while (client.options.useKey.wasPressed()) {}

            if (lmbEdge) lastLmbDownMs = now;
            if (rmbEdge) lastRmbDownMs = now;

            if (!ultFiredThisChord && lmb && rmb && Math.abs(lastLmbDownMs - lastRmbDownMs) <= CHORD_WINDOW_MS) {
                ultFiredThisChord = true;
                ClientPlayNetworking.send(new ModPayloads.ActivateUltimatePayload());
            } else if (!ultFiredThisChord && (lmbEdge || rmbEdge)
                && Math.abs(lastLmbDownMs - lastRmbDownMs) <= CHORD_WINDOW_MS) {
                ultFiredThisChord = true;
                ClientPlayNetworking.send(new ModPayloads.ActivateUltimatePayload());
            }
            if (!lmb && !rmb) {
                ultFiredThisChord = false;
            }
        } else {
            ultFiredThisChord = false;
            // Left click -> Divine Suppression
            if (lmbEdge) {
                ClientPlayNetworking.send(new ModPayloads.DivineSuppressionPayload());
            }
            // Shift + Right click on air/block -> open Release GUI (targeting a mob uses Item.useOnEntity directly)
            if (rmbEdge && client.player.isSneaking() && !(client.crosshairTarget instanceof EntityHitResult)) {
                ClientPlayNetworking.send(new ModPayloads.CaptureOrGuiPayload(-1));
            }
        }

        prevLmb = lmb;
        prevRmb = rmb;
    }
}
