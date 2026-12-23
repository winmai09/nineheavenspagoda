package com.gammastudio.nineheavenspagoda.mixin.client;

import com.gammastudio.nineheavenspagoda.client.cinematic.CinematicCameraController;
import com.gammastudio.nineheavenspagoda.client.cinematic.CinematicTimeline;
import com.gammastudio.nineheavenspagoda.config.ModConfig;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Isolated Client Mixin: applies temporary cinematic FOV offsets during the ultimate
 * without ever modifying the player's saved Minecraft FOV option.
 */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Inject(method = "method_3196", at = @At("RETURN"), cancellable = true, remap = false)
    private void nhp$applyCinematicFov(Camera camera, float tickDelta, boolean changingFov,
                                       CallbackInfoReturnable<Double> cir) {
        if (!CinematicCameraController.isActive()) return;
        CinematicTimeline.CameraShot shot = CinematicCameraController.getCurrentShot(tickDelta);
        if (shot == null) return;
        double fov = ModConfig.get().cinematicFov + shot.fovOffset();
        cir.setReturnValue(Math.max(35.0, Math.min(110.0, fov)));
    }
}
