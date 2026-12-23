package com.gammastudio.nineheavenspagoda.mixin.client;

import com.gammastudio.nineheavenspagoda.client.cinematic.CinematicCameraController;
import com.gammastudio.nineheavenspagoda.client.gui.CinematicHudOverlay;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Isolated Client Mixin: temporarily hides standard gameplay HUD during active cinematic
 * playback and renders the clean letterbox / subtitle / Hold-ESC skip overlay instead.
 */
@Mixin(InGameHud.class)
public abstract class InGameHudMixin {
    @Inject(method = "method_1753", at = @At("HEAD"), cancellable = true, remap = false)
    private void nhp$hideHudDuringCinematic(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        if (!CinematicCameraController.shouldHideHud()) return;
        MinecraftClient client = MinecraftClient.getInstance();
        CinematicHudOverlay.renderCinematicOverlay(
            context,
            client.textRenderer,
            context.getScaledWindowWidth(),
            context.getScaledWindowHeight(),
            CinematicCameraController.getElapsedSeconds()
        );
        ci.cancel();
    }
}
