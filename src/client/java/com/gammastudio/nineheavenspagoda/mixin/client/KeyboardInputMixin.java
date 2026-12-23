package com.gammastudio.nineheavenspagoda.mixin.client;

import com.gammastudio.nineheavenspagoda.client.cinematic.CinematicCameraController;
import net.minecraft.client.input.Input;
import net.minecraft.client.input.KeyboardInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Isolated Client Mixin: zeroes movement/jump/sneak cleanly during cinematic playback
 * without mutating player keybindings.
 */
@Mixin(KeyboardInput.class)
public abstract class KeyboardInputMixin extends Input {
    @Inject(method = "method_3129", at = @At("TAIL"), remap = false)
    private void nhp$suppressMovementDuringCinematic(boolean slowDown, float slowDownFactor, CallbackInfo ci) {
        if (!CinematicCameraController.isInputLocked()) return;
        this.pressingForward = false;
        this.pressingBack = false;
        this.pressingLeft = false;
        this.pressingRight = false;
        this.movementForward = 0.0f;
        this.movementSideways = 0.0f;
        this.jumping = false;
        this.sneaking = false;
    }
}
