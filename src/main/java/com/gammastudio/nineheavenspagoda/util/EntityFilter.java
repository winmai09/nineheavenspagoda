package com.gammastudio.nineheavenspagoda.util;

import com.gammastudio.nineheavenspagoda.config.ModConfig;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.boss.WitherEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.mob.ElderGuardianEntity;
import net.minecraft.entity.mob.EvokerEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PiglinBruteEntity;
import net.minecraft.entity.mob.RavagerEntity;
import net.minecraft.entity.mob.WardenEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;

public final class EntityFilter {
    private EntityFilter() {}

    public static boolean isBoss(Entity entity) {
        return entity instanceof EnderDragonEntity
            || entity instanceof WitherEntity
            || entity instanceof WardenEntity
            || entity instanceof ElderGuardianEntity;
    }

    public static boolean isElite(Entity entity) {
        return entity instanceof RavagerEntity
            || entity instanceof PiglinBruteEntity
            || entity instanceof EvokerEntity
            || (entity instanceof LivingEntity living && living.getMaxHealth() >= 50.0f && !isBoss(entity));
    }

    public static int energyForKill(Entity entity) {
        if (isBoss(entity)) return 50;
        if (isElite(entity)) return 10;
        if (entity instanceof HostileEntity) return 5;
        return 0;
    }

    public static boolean isProtectedId(Entity entity, ModConfig config) {
        String id = Registries.ENTITY_TYPE.getId(entity.getType()).toString();
        return config.protectedEntityIds != null && config.protectedEntityIds.contains(id);
    }

    public static boolean isValidCaptureTarget(Entity entity) {
        if (!(entity instanceof MobEntity mob)) return false;
        if (!mob.isAlive() || mob.isRemoved()) return false;
        if (mob instanceof PlayerEntity) return false;
        if (isBoss(mob)) return false;
        if (mob instanceof TameableEntity tame && tame.isTamed()) return false;
        if (mob instanceof VillagerEntity) return false;
        if (mob.hasVehicle() || mob.hasPassengers()) return false;
        if (isProtectedId(mob, ModConfig.get())) return false;
        // Only allow ordinary hostile mobs
        return mob instanceof HostileEntity;
    }

    public static boolean isValidUltimateTarget(Entity entity, ServerPlayerEntity caster, ModConfig config) {
        if (!(entity instanceof LivingEntity living)) return false;
        if (!living.isAlive() || living.isRemoved() || living.isSpectator()) return false;
        if (living.getUuid().equals(caster.getUuid())) return false;
        if (living instanceof PlayerEntity) return false; // Never damage friendly players
        if (living instanceof TameableEntity tame && tame.isTamed()) return false;
        if (living instanceof VillagerEntity) return false;
        if (living instanceof AnimalEntity && !config.damagePassiveAnimals) return false;
        if (isProtectedId(living, config)) return false;
        if (living.isInvulnerable()) return false;
        return true;
    }

    public static boolean isValidSuppressionTarget(Entity entity, ServerPlayerEntity caster) {
        if (!(entity instanceof LivingEntity living)) return false;
        if (!living.isAlive() || living.isSpectator()) return false;
        if (living.getUuid().equals(caster.getUuid())) return false;
        if (living instanceof PlayerEntity) return false;
        if (living instanceof TameableEntity tame && tame.isTamed()) return false;
        if (living instanceof VillagerEntity) return false;
        return living instanceof HostileEntity || isBoss(living);
    }

    public static float computeUltimateDamage(LivingEntity target, ModConfig config) {
        float dmg = config.ultimateDamage;
        if (isBoss(target)) {
            dmg *= config.bossDamageMultiplier;
            if (config.bossDamageLimit > 0.0f) {
                dmg = Math.min(dmg, config.bossDamageLimit);
            }
        }
        return dmg;
    }
}
