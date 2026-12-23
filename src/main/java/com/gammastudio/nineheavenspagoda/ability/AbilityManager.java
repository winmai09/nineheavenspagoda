package com.gammastudio.nineheavenspagoda.ability;

import com.gammastudio.nineheavenspagoda.network.ModPayloads;
import com.gammastudio.nineheavenspagoda.sound.ModSounds;
import com.gammastudio.nineheavenspagoda.util.EntityFilter;
import com.gammastudio.nineheavenspagoda.util.PagodaData;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class AbilityManager {
    public static final float SUPPRESSION_DAMAGE = 80.0f;
    public static final double SUPPRESSION_RADIUS = 8.0;
    public static final int SUPPRESSION_COOLDOWN_TICKS = 60; // 3 seconds
    public static final int SUPPRESSION_IMPACT_DELAY = 18;   // 0.9s flight + descent

    public static final float BARRIER_RADIUS = 6.0f;
    public static final int BARRIER_DURATION_TICKS = 200;    // 10 seconds
    public static final int BARRIER_COOLDOWN_TICKS = 400;    // 20 seconds

    private static final List<PendingSuppression> SUPPRESSIONS = new ArrayList<>();
    private static final List<ActiveBarrier> BARRIERS = new ArrayList<>();

    private static final class PendingSuppression {
        final UUID casterUuid;
        final RegistryKey<World> dimension;
        final Vec3d impactPos;
        int ticksRemaining;

        PendingSuppression(UUID casterUuid, RegistryKey<World> dimension, Vec3d impactPos, int ticksRemaining) {
            this.casterUuid = casterUuid;
            this.dimension = dimension;
            this.impactPos = impactPos;
            this.ticksRemaining = ticksRemaining;
        }
    }

    private static final class ActiveBarrier {
        final UUID ownerUuid;
        final RegistryKey<World> dimension;
        final Vec3d center;
        final float radius;
        int ticksRemaining;

        ActiveBarrier(UUID ownerUuid, RegistryKey<World> dimension, Vec3d center, float radius, int ticksRemaining) {
            this.ownerUuid = ownerUuid;
            this.dimension = dimension;
            this.center = center;
            this.radius = radius;
            this.ticksRemaining = ticksRemaining;
        }
    }

    private AbilityManager() {}

    public static void triggerDivineSuppression(ServerPlayerEntity player) {
        ItemStack stack = PagodaData.findHeldPagoda(player);
        if (stack.isEmpty()) return;

        ServerWorld world = player.getServerWorld();
        long now = world.getTime();
        long cdEnd = PagodaData.getSuppressionCooldownEnd(stack);
        if (!player.isCreative() && now < cdEnd) {
            double rem = Math.ceil((cdEnd - now) / 2.0) / 10.0;
            player.sendMessage(Text.translatable("msg.nineheavenspagoda.cooldown", rem).formatted(Formatting.GOLD), true);
            return;
        }

        // Aim target: raycast block/entity up to 40 blocks, preferring hostile mob along sightline
        Vec3d start = player.getEyePos();
        Vec3d look = player.getRotationVec(1.0f);
        Vec3d end = start.add(look.multiply(40.0));

        Vec3d targetPos = null;
        double bestDist = Double.MAX_VALUE;
        Box search = new Box(start, end).expand(2.5);
        for (LivingEntity cand : world.getEntitiesByClass(LivingEntity.class, search,
                e -> EntityFilter.isValidSuppressionTarget(e, player))) {
            Vec3d toCand = cand.getPos().add(0, cand.getHeight() * 0.5, 0).subtract(start);
            double proj = toCand.dotProduct(look);
            if (proj <= 0 || proj > 40.0) continue;
            Vec3d closest = start.add(look.multiply(proj));
            if (closest.squaredDistanceTo(cand.getPos().add(0, cand.getHeight() * 0.5, 0)) <= 9.0 && proj < bestDist) {
                bestDist = proj;
                targetPos = cand.getPos();
            }
        }
        if (targetPos == null) {
            HitResult hr = world.raycast(new RaycastContext(start, end,
                RaycastContext.ShapeType.OUTLINE, RaycastContext.FluidHandling.NONE, player));
            targetPos = hr.getPos();
        }

        PagodaData.setSuppressionCooldownEnd(stack, now + SUPPRESSION_COOLDOWN_TICKS);
        SUPPRESSIONS.add(new PendingSuppression(player.getUuid(), world.getRegistryKey(), targetPos, SUPPRESSION_IMPACT_DELAY));

        world.playSound(null, player.getX(), player.getY(), player.getZ(),
            ModSounds.PAGODA_SUMMON, SoundCategory.PLAYERS, 0.9f, 1.35f);

        ModPayloads.SuppressionEffectPayload fx = new ModPayloads.SuppressionEffectPayload(
            start.x, start.y, start.z,
            targetPos.x, targetPos.y, targetPos.z,
            SUPPRESSION_IMPACT_DELAY + 18
        );
        broadcastToNearby(world, targetPos, 128.0, fx);
    }

    public static void triggerHeavenlyBarrier(ServerPlayerEntity player) {
        ItemStack stack = PagodaData.findHeldPagoda(player);
        if (stack.isEmpty()) return;

        ServerWorld world = player.getServerWorld();
        long now = world.getTime();
        long cdEnd = PagodaData.getBarrierCooldownEnd(stack);
        if (!player.isCreative() && now < cdEnd) {
            double rem = Math.ceil((cdEnd - now) / 2.0) / 10.0;
            player.sendMessage(Text.translatable("msg.nineheavenspagoda.cooldown", rem).formatted(Formatting.GOLD), true);
            return;
        }

        Vec3d center = player.getPos();
        PagodaData.setBarrierCooldownEnd(stack, now + BARRIER_COOLDOWN_TICKS);
        BARRIERS.add(new ActiveBarrier(player.getUuid(), world.getRegistryKey(), center, BARRIER_RADIUS, BARRIER_DURATION_TICKS));

        world.playSound(null, center.x, center.y, center.z,
            ModSounds.FORMATION_ACTIVATE, SoundCategory.PLAYERS, 1.0f, 1.05f);

        ModPayloads.BarrierEffectPayload fx = new ModPayloads.BarrierEffectPayload(
            player.getUuid(), center.x, center.y, center.z, BARRIER_RADIUS, BARRIER_DURATION_TICKS);
        broadcastToNearby(world, center, 128.0, fx);
    }

    public static void handleShiftRightClick(ServerPlayerEntity player, int targetEntityId) {
        ItemStack stack = PagodaData.findHeldPagoda(player);
        if (stack.isEmpty()) return;
        ServerWorld world = player.getServerWorld();

        if (targetEntityId >= 0) {
            Entity entity = world.getEntityById(targetEntityId);
            if (entity instanceof LivingEntity living) {
                tryCaptureEntity(player, living);
                return;
            }
        }
        // Open Captured Mobs GUI
        NbtCompound wrapper = new NbtCompound();
        NbtList list = new NbtList();
        for (NbtCompound mob : PagodaData.getCapturedMobs(stack)) {
            list.add(mob);
        }
        wrapper.put("Mobs", list);
        ServerPlayNetworking.send(player, new ModPayloads.OpenCaptureGuiPayload(wrapper));
    }

    public static void tryCaptureEntity(ServerPlayerEntity player, LivingEntity target) {
        ItemStack stack = PagodaData.findHeldPagoda(player);
        if (stack.isEmpty()) return;

        if (!EntityFilter.isValidCaptureTarget(target)) {
            player.sendMessage(Text.translatable("msg.nineheavenspagoda.capture_invalid").formatted(Formatting.RED), true);
            return;
        }
        if (PagodaData.getCapturedCount(stack) >= PagodaData.MAX_CAPTURED_MOBS) {
            player.sendMessage(Text.translatable("msg.nineheavenspagoda.capture_full").formatted(Formatting.RED), true);
            return;
        }

        NbtCompound saved = new NbtCompound();
        if (!target.saveSelfNbt(saved)) {
            player.sendMessage(Text.translatable("msg.nineheavenspagoda.capture_invalid").formatted(Formatting.RED), true);
            return;
        }
        String displayName = target.getDisplayName().getString();
        saved.putString("DisplayNameCache", displayName);
        saved.putFloat("HealthCache", target.getHealth());

        if (PagodaData.addCapturedMob(stack, saved)) {
            target.discard(); // Atomic discard strictly AFTER successful NBT storage
            int energy = PagodaData.addEnergy(stack, 10);
            ServerPlayNetworking.send(player, new ModPayloads.SyncEnergyPayload(energy));
            int count = PagodaData.getCapturedCount(stack);
            player.sendMessage(Text.translatable("msg.nineheavenspagoda.capture_success", displayName, count)
                .formatted(Formatting.GOLD), true);
            player.getServerWorld().playSound(null, player.getX(), player.getY(), player.getZ(),
                ModSounds.PAGODA_BELL_03, SoundCategory.PLAYERS, 0.85f, 1.2f);
        }
    }

    public static void releaseCapturedMob(ServerPlayerEntity player, int slotIndex) {
        ItemStack stack = PagodaData.findHeldPagoda(player);
        if (stack.isEmpty()) return;
        NbtCompound mobNbt = PagodaData.popCapturedMob(stack, slotIndex);
        if (mobNbt == null) return;
        spawnFromNbt(player, mobNbt);
    }

    public static void releaseAllCapturedMobs(ServerPlayerEntity player) {
        ItemStack stack = PagodaData.findHeldPagoda(player);
        if (stack.isEmpty()) return;
        List<NbtCompound> all = PagodaData.clearCapturedMobs(stack);
        for (int i = 0; i < all.size(); i++) {
            spawnFromNbt(player, all.get(i), i);
        }
    }

    private static void spawnFromNbt(ServerPlayerEntity player, NbtCompound mobNbt) {
        spawnFromNbt(player, mobNbt, 0);
    }

    private static void spawnFromNbt(ServerPlayerEntity player, NbtCompound mobNbt, int offsetIdx) {
        ServerWorld world = player.getServerWorld();
        NbtCompound clean = mobNbt.copy();
        String cachedName = clean.getString("DisplayNameCache");
        clean.remove("DisplayNameCache");
        clean.remove("HealthCache");
        clean.remove("UUID");

        Optional<Entity> opt = EntityType.getEntityFromNbt(clean, world);
        if (opt.isEmpty()) return;
        Entity entity = opt.get();
        double angle = offsetIdx * (Math.PI * 2.0 / 9.0);
        Vec3d forward = player.getRotationVec(1.0f).normalize();
        double sx = player.getX() + forward.x * 2.8 + Math.cos(angle) * (offsetIdx > 0 ? 1.5 : 0.0);
        double sz = player.getZ() + forward.z * 2.8 + Math.sin(angle) * (offsetIdx > 0 ? 1.5 : 0.0);
        entity.refreshPositionAndAngles(sx, player.getY() + 0.3, sz, player.getYaw() + 180.0f, 0.0f);
        world.spawnEntity(entity);
        world.playSound(null, sx, player.getY(), sz, ModSounds.PAGODA_BELL_02, SoundCategory.PLAYERS, 0.8f, 1.0f);
        player.sendMessage(Text.translatable("msg.nineheavenspagoda.release_success",
            cachedName.isEmpty() ? entity.getDisplayName().getString() : cachedName).formatted(Formatting.YELLOW), true);
    }

    public static void tick(MinecraftServer server) {
        // Pending Divine Suppressions
        Iterator<PendingSuppression> sIt = SUPPRESSIONS.iterator();
        while (sIt.hasNext()) {
            PendingSuppression s = sIt.next();
            s.ticksRemaining--;
            if (s.ticksRemaining <= 0) {
                ServerWorld world = server.getWorld(s.dimension);
                ServerPlayerEntity caster = server.getPlayerManager().getPlayer(s.casterUuid);
                if (world != null && caster != null) {
                    applySuppressionImpact(world, caster, s.impactPos);
                }
                sIt.remove();
            }
        }

        // Active Heavenly Barriers
        Iterator<ActiveBarrier> bIt = BARRIERS.iterator();
        while (bIt.hasNext()) {
            ActiveBarrier b = bIt.next();
            b.ticksRemaining--;
            ServerWorld world = server.getWorld(b.dimension);
            if (world == null || b.ticksRemaining <= 0) {
                bIt.remove();
                continue;
            }
            Box box = new Box(b.center, b.center).expand(b.radius + 1.2);
            // Block hostile projectiles
            for (ProjectileEntity proj : world.getEntitiesByClass(ProjectileEntity.class, box, p -> p.isAlive())) {
                Entity owner = proj.getOwner();
                if (owner instanceof PlayerEntity) continue;
                if (proj.getPos().squaredDistanceTo(b.center) <= b.radius * b.radius) {
                    proj.discard();
                }
            }
            // Repel hostile mobs outward cleanly
            for (HostileEntity mob : world.getEntitiesByClass(HostileEntity.class, box, HostileEntity::isAlive)) {
                Vec3d diff = mob.getPos().subtract(b.center);
                double distSq = diff.horizontalLengthSquared();
                if (distSq < b.radius * b.radius) {
                    Vec3d push = (distSq < 0.01 ? new Vec3d(1, 0, 0) : new Vec3d(diff.x, 0, diff.z).normalize());
                    mob.setVelocity(push.x * 0.72, Math.max(mob.getVelocity().y, 0.22), push.z * 0.72);
                    mob.velocityModified = true;
                }
            }
        }
    }

    private static void applySuppressionImpact(ServerWorld world, ServerPlayerEntity caster, Vec3d pos) {
        world.playSound(null, pos.x, pos.y, pos.z, ModSounds.SEALING_IMPACT, SoundCategory.PLAYERS, 1.0f, 1.15f);
        Box box = new Box(pos, pos).expand(SUPPRESSION_RADIUS, 6.0, SUPPRESSION_RADIUS);
        for (LivingEntity target : world.getEntitiesByClass(LivingEntity.class, box,
                e -> EntityFilter.isValidSuppressionTarget(e, caster))) {
            if (target.getPos().squaredDistanceTo(pos) <= SUPPRESSION_RADIUS * SUPPRESSION_RADIUS) {
                target.damage(world.getDamageSources().playerAttack(caster), SUPPRESSION_DAMAGE);
                target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 100, 1));
                target.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 100, 1));
            }
        }
    }

    private static void broadcastToNearby(ServerWorld world, Vec3d pos, double radius, net.minecraft.network.packet.CustomPayload payload) {
        double rSq = radius * radius;
        for (ServerPlayerEntity p : world.getPlayers()) {
            if (p.squaredDistanceTo(pos) <= rSq) {
                ServerPlayNetworking.send(p, payload);
            }
        }
    }
}
