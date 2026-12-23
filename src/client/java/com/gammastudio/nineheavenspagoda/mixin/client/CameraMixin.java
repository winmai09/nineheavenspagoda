package com.gammastudio.nineheavenspagoda.mixin.client;

import com.gammastudio.nineheavenspagoda.client.cinematic.CinematicCameraController;
import com.gammastudio.nineheavenspagoda.client.cinematic.CinematicTimeline;
import com.gammastudio.nineheavenspagoda.config.ModConfig;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Isolated Client Mixin: overrides camera transform strictly during active Nine Heavens Pagoda
 * cinematic playback so the caster's actual player entity renders in third person.
 */
@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow(remap = false) private boolean field_18719; // thirdPerson
    @Shadow(remap = false) protected abstract void method_19327(double x, double y, double z); // setPos
    @Shadow(remap = false) protected abstract void method_19325(float yaw, float pitch); // setRotation

    @Inject(method = "method_19321", at = @At("TAIL"), remap = false)
    private void nhp$applyCinematicCamera(BlockView area, Entity focusedEntity, boolean thirdPerson,
                                          boolean inverseView, float tickDelta, CallbackInfo ci) {
        if (!CinematicCameraController.isActive()) return;
        CinematicTimeline.CameraShot shot = CinematicCameraController.getCurrentShot(tickDelta);
        if (shot == null) return;

        float shakeAmp = shot.shake() * ModConfig.get().cameraShakeIntensity;
        float t = CinematicCameraController.getElapsedSeconds() * 31.0f;
        double sx = Math.sin(t * 1.7) * shakeAmp * 0.25;
        double sy = Math.cos(t * 2.3) * shakeAmp * 0.22;
        double sz = Math.sin(t * 1.3) * shakeAmp * 0.20;

        Vec3d pos = shot.pos().add(sx, sy, sz);
        Vec3d dir = shot.lookAt().subtract(pos);
        double horiz = Math.sqrt(dir.x * dir.x + dir.z * dir.z);
        float yaw = (float) (MathHelper.atan2(dir.z, dir.x) * (180.0 / Math.PI)) - 90.0f;
        float pitch = (float) -(MathHelper.atan2(dir.y, horiz) * (180.0 / Math.PI));

        this.field_18719 = true;
        this.method_19327(pos.x, pos.y, pos.z);
        this.method_19325(yaw, pitch);
    }
}
