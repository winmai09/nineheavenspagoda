package com.gammastudio.nineheavenspagoda.cinematic;

import com.gammastudio.nineheavenspagoda.NineHeavensPagodaMod;
import com.gammastudio.nineheavenspagoda.config.ModConfig;
import com.gammastudio.nineheavenspagoda.util.EntityFilter;
import net.minecraft.entity.LivingEntity;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.UUID;

public final class UltimateCinematicInstance {
    public static final double SEAL_RADIUS = 250.0;

    public final UUID casterUuid;
    public final RegistryKey<World> dimension;
    public final Vec3d originPos;
    public final float casterYaw;
    public final long randomSeed;
    public final boolean previewMode;

    public int elapsedTicks;
    public boolean damageApplied = false;
    public boolean completed = false;
    public boolean cancelled = false;
    public boolean skipped = false;

    // Preserved caster state for fail-safe restoration
    private final Vec3d savedPos;
    private final float savedYaw;
    private final float savedPitch;
    private final boolean savedNoGravity;
    private final boolean savedInvulnerable;

    public UltimateCinematicInstance(ServerPlayerEntity caster, int startTick, long randomSeed, boolean previewMode) {
        this.casterUuid = caster.getUuid();
        this.dimension = caster.getServerWorld().getRegistryKey();
        this.originPos = caster.getPos();
        this.casterYaw = caster.getYaw();
        this.randomSeed = randomSeed;
        this.previewMode = previewMode;
        this.elapsedTicks = Math.max(0, Math.min(CinematicPhase.TOTAL_TICKS - 1, startTick));

        this.savedPos = caster.getPos();
        this.savedYaw = caster.getYaw();
        this.savedPitch = caster.getPitch();
        this.savedNoGravity = caster.hasNoGravity();
        this.savedInvulnerable = caster.isInvulnerable();

        // Freeze caster safely without permanently changing game mode
        caster.setVelocity(Vec3d.ZERO);
        caster.velocityModified = true;
        caster.setNoGravity(true);
    }

    public CinematicPhase currentPhase() {
        return CinematicPhase.fromTick(elapsedTicks);
    }

    public void tick(MinecraftServer server) {
        if (completed || cancelled) return;

        try {
            ServerWorld world = server.getWorld(dimension);
            ServerPlayerEntity caster = server.getPlayerManager().getPlayer(casterUuid);
            if (world == null || caster == null || !caster.isAlive()) {
                cancel(server);
                return;
            }

            // Hold caster anchored gently at activation position (prevent fall/knockback)
            caster.setVelocity(Vec3d.ZERO);
            caster.velocityModified = true;
            if (caster.squaredDistanceTo(savedPos) > 0.25) {
                caster.teleport(world, savedPos.x, savedPos.y, savedPos.z, savedYaw, savedPitch);
            }

            // Phase 5 levitation pull toward sealing aperture (ticks 650..726)
            if (!previewMode && elapsedTicks >= 650 && elapsedTicks < CinematicPhase.SEAL_IMPACT_TICK && (elapsedTicks % 4 == 0)) {
                pullTargetsUpward(world, caster);
            }

            // Apply ultimate sealing effect EXACTLY ONCE at climax tick 728 ("ผนึก!")
            if (!previewMode && !damageApplied && elapsedTicks >= CinematicPhase.SEAL_IMPACT_TICK) {
                applyUltimateDamageOnce(world, caster);
            }

            elapsedTicks++;
            if (elapsedTicks >= CinematicPhase.TOTAL_TICKS) {
                complete(server);
            }
        } catch (Exception ex) {
            NineHeavensPagodaMod.LOGGER.error("Exception in Nine Heavens Pagoda cinematic tick; recovering safely.", ex);
            cancel(server);
        }
    }

    private void pullTargetsUpward(ServerWorld world, ServerPlayerEntity caster) {
        ModConfig cfg = ModConfig.get();
        Box area = new Box(originPos, originPos).expand(SEAL_RADIUS, 160.0, SEAL_RADIUS);
        Vec3d pullAnchor = originPos.add(0, 120.0, 0);
        for (LivingEntity e : world.getEntitiesByClass(LivingEntity.class, area,
                ent -> EntityFilter.isValidUltimateTarget(ent, caster, cfg))) {
            if (e.getPos().squaredDistanceTo(originPos) <= SEAL_RADIUS * SEAL_RADIUS) {
                Vec3d dir = pullAnchor.subtract(e.getPos());
                double len = dir.length();
                if (len > 2.0) {
                    Vec3d vel = dir.multiply(0.18 / len).add(0, 0.24, 0);
                    e.setVelocity(vel.x, Math.min(0.65, vel.y), vel.z);
                    e.velocityModified = true;
                }
            }
        }
    }

    public void applyUltimateDamageOnce(ServerWorld world, ServerPlayerEntity caster) {
        if (previewMode || damageApplied) return;
        damageApplied = true;
        ModConfig cfg = ModConfig.get();
        Box area = new Box(originPos, originPos).expand(SEAL_RADIUS, 200.0, SEAL_RADIUS);
        for (LivingEntity target : world.getEntitiesByClass(LivingEntity.class, area,
                ent -> EntityFilter.isValidUltimateTarget(ent, caster, cfg))) {
            double hDistSq = (target.getX() - originPos.x) * (target.getX() - originPos.x)
                           + (target.getZ() - originPos.z) * (target.getZ() - originPos.z);
            if (hDistSq <= SEAL_RADIUS * SEAL_RADIUS) {
                float dmg = EntityFilter.computeUltimateDamage(target, cfg);
                // Uses playerAttack source so normal loot and XP behavior are preserved cleanly
                target.damage(world.getDamageSources().playerAttack(caster), dmg);
            }
        }
    }

    public void skipToResult(MinecraftServer server) {
        if (completed || cancelled) return;
        skipped = true;
        ServerWorld world = server.getWorld(dimension);
        ServerPlayerEntity caster = server.getPlayerManager().getPlayer(casterUuid);
        if (world != null && caster != null && !previewMode && !damageApplied) {
            applyUltimateDamageOnce(world, caster);
        }
        restorePlayer(server);
        completed = true;
    }

    public void complete(MinecraftServer server) {
        if (completed || cancelled) return;
        restorePlayer(server);
        completed = true;
    }

    public void cancel(MinecraftServer server) {
        if (completed || cancelled) return;
        restorePlayer(server);
        cancelled = true;
    }

    public void restorePlayer(MinecraftServer server) {
        ServerPlayerEntity caster = server.getPlayerManager().getPlayer(casterUuid);
        if (caster != null) {
            caster.setNoGravity(savedNoGravity);
            caster.setInvulnerable(savedInvulnerable);
            caster.setVelocity(Vec3d.ZERO);
            caster.velocityModified = true;
        }
    }
}
