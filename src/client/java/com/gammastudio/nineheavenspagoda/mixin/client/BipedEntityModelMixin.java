package com.gammastudio.nineheavenspagoda.mixin.client;

import com.gammastudio.nineheavenspagoda.client.cinematic.CinematicPoseHelper;
import com.gammastudio.nineheavenspagoda.client.cinematic.CinematicTimeline;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Isolated Client Mixin: animates the caster's shoulder, right arm, head, and torso
 * naturally across all 6 cinematic phases while keeping their real skin, custom hair,
 * armor, outer sleeve layers, capes, and compatible cosmetic avatars intact.
 */
@Mixin(BipedEntityModel.class)
public abstract class BipedEntityModelMixin<T extends LivingEntity> {
    @Shadow @Final public ModelPart rightArm;
    @Shadow @Final public ModelPart leftArm;
    @Shadow @Final public ModelPart head;
    @Shadow @Final public ModelPart hat;
    @Shadow @Final public ModelPart body;

    @Inject(method = "setAngles(Lnet/minecraft/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void nhp$poseCasterArm(T entity, float limbAngle, float limbDistance,
                                   float animationProgress, float headYaw, float headPitch, CallbackInfo ci) {
        if (!(entity instanceof AbstractClientPlayerEntity player)) return;
        if (!CinematicPoseHelper.isCasting(player.getUuid())) return;

        float sec = CinematicPoseHelper.getElapsedSeconds(player.getUuid());
        float sway = (float) Math.sin(sec * 1.4f) * 0.03f;

        if (sec < 5.0f) {
            // Phase 1: calmly extend right palm forward
            float u = CinematicTimeline.smootherStep(sec / 5.0f);
            rightArm.pitch = MathHelper.lerp(u, 0f, -1.45f) + sway;
            rightArm.yaw = MathHelper.lerp(u, 0f, -0.18f);
            rightArm.roll = MathHelper.lerp(u, 0f, -0.12f);
            head.pitch = MathHelper.lerp(u, 0f, 0.14f);
        } else if (sec < 12.0f) {
            // Phase 2: raise right arm gracefully toward the heavens
            float u = CinematicTimeline.smootherStep((sec - 5.0f) / 7.0f);
            rightArm.pitch = MathHelper.lerp(u, -1.45f, -2.75f) + sway;
            rightArm.yaw = -0.12f;
            rightArm.roll = -0.18f;
            head.pitch = MathHelper.lerp(u, 0.14f, -0.45f);
        } else if (sec < 30.0f) {
            // Phase 3 & 4: sustain majestic skyward arm command
            rightArm.pitch = -2.75f + sway;
            rightArm.yaw = -0.10f;
            rightArm.roll = -0.20f + sway * 0.5f;
            head.pitch = -0.32f;
        } else if (sec < 38.0f) {
            // Phase 5: lower slightly during calm decree -> decisive seal press at 36.2s!
            if (sec < 35.8f) {
                float u = CinematicTimeline.smootherStep((sec - 30.0f) / 5.8f);
                rightArm.pitch = MathHelper.lerp(u, -2.75f, -2.05f);
                head.pitch = MathHelper.lerp(u, -0.32f, 0.0f);
            } else {
                float u = CinematicTimeline.smootherStep((sec - 35.8f) / 0.65f);
                rightArm.pitch = MathHelper.lerp(u, -2.05f, -1.35f);
                head.pitch = MathHelper.lerp(u, 0.0f, 0.18f);
            }
            rightArm.yaw = -0.06f;
            rightArm.roll = -0.08f;
        } else {
            // Phase 6: gently lower arm back to idle rest
            float u = CinematicTimeline.smootherStep((sec - 38.0f) / 7.0f);
            rightArm.pitch = MathHelper.lerp(u, -1.35f, 0.0f);
            rightArm.yaw = MathHelper.lerp(u, -0.06f, 0.0f);
            rightArm.roll = MathHelper.lerp(u, -0.08f, 0.0f);
            head.pitch = MathHelper.lerp(u, 0.18f, 0.0f);
        }

        // Gentle poise on left arm & mirror hat angle with head
        leftArm.pitch = 0.08f + sway;
        leftArm.roll = -0.06f;
        body.pitch = 0.0f;
        hat.copyTransform(head);
    }
}
