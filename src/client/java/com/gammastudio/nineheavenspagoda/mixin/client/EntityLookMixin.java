package com.gammastudio.nineheavenspagoda.mixin.client;

import com.gammastudio.nineheavenspagoda.client.cinematic.CinematicCameraController;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Isolated Client Mixin: prevents unintended mouse camera rotation strictly on the local
 * casting player while the cinematic camera is active.
 */
@Mixin(Entity.class)
public abstract class EntityLookMixin {
    @Inject(method = "method_5872", at = @At("HEAD"), cancellable = true, remap = false)
    private void nhp$lockLookDuringCinematic(double cursorDeltaX, double cursorDeltaY, CallbackInfo ci) {
        if ((Object) this instanceof ClientPlayerEntity && CinematicCameraController.isCameraLocked()) {
            ci.cancel();
        }
    }
}
