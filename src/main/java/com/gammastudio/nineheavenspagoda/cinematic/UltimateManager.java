package com.gammastudio.nineheavenspagoda.cinematic;

import com.gammastudio.nineheavenspagoda.config.ModConfig;
import com.gammastudio.nineheavenspagoda.network.ModPayloads;
import com.gammastudio.nineheavenspagoda.util.PagodaData;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class UltimateManager {
    private static final Map<UUID, UltimateCinematicInstance> ACTIVE = new ConcurrentHashMap<>();

    private UltimateManager() {}

    public static boolean isCasting(UUID playerUuid) {
        return ACTIVE.containsKey(playerUuid);
    }

    public static int activeCount() {
        return ACTIVE.size();
    }

    public static UltimateCinematicInstance getInstance(UUID playerUuid) {
        return ACTIVE.get(playerUuid);
    }

    public static boolean tryActivateUltimate(ServerPlayerEntity caster, boolean previewMode, int startTick) {
        if (isCasting(caster.getUuid())) return false;

        ModConfig cfg = ModConfig.get();
        if (!previewMode && ACTIVE.size() >= cfg.maxSimultaneousUltimates) {
            caster.sendMessage(Text.translatable("msg.nineheavenspagoda.max_ultimates").formatted(Formatting.RED), true);
            return false;
        }

        if (!previewMode) {
            ItemStack pagoda = PagodaData.findHeldPagoda(caster);
            if (pagoda.isEmpty()) return false;

            ServerWorld world = caster.getServerWorld();
            long now = world.getTime();
            long cdEnd = PagodaData.getUltimateCooldownEnd(pagoda);
            boolean enforceCd = !caster.isCreative() || cfg.creativeUltimateCooldown;
            if (enforceCd && now < cdEnd) {
                long remSec = Math.max(1L, (cdEnd - now + 19L) / 20L);
                caster.sendMessage(Text.translatable("msg.nineheavenspagoda.cooldown", remSec).formatted(Formatting.GOLD), true);
                return false;
            }

            int energy = PagodaData.getEnergy(pagoda);
            if (energy < PagodaData.MAX_ENERGY && !caster.isCreative()) {
                caster.sendMessage(Text.translatable("msg.nineheavenspagoda.energy_low", energy).formatted(Formatting.RED), true);
                return false;
            }

            // Consume energy and set cooldown authoritatively once
            if (!caster.isCreative()) {
                PagodaData.setEnergy(pagoda, 0);
                ServerPlayNetworking.send(caster, new ModPayloads.SyncEnergyPayload(0));
            }
            if (enforceCd) {
                PagodaData.setUltimateCooldownEnd(pagoda, now + cfg.ultimateCooldownSeconds * 20L);
            }
        }

        long seed = caster.getServerWorld().getRandom().nextLong();
        UltimateCinematicInstance inst = new UltimateCinematicInstance(caster, startTick, seed, previewMode);
        ACTIVE.put(caster.getUuid(), inst);

        broadcastSync(caster.getServerWorld(), inst, 0);
        return true;
    }

    public static void skipForPlayer(ServerPlayerEntity player) {
        UltimateCinematicInstance inst = ACTIVE.remove(player.getUuid());
        if (inst == null) return;
        if (!ModConfig.get().allowSkipCinematic) {
            ACTIVE.put(player.getUuid(), inst);
            return;
        }
        inst.skipToResult(player.getServer());
        ServerWorld world = player.getServer().getWorld(inst.dimension);
        if (world != null) broadcastSync(world, inst, 4);
    }

    public static void cancelForPlayer(UUID playerUuid, boolean restoreOnly) {
        UltimateCinematicInstance inst = ACTIVE.remove(playerUuid);
        if (inst == null) return;
        inst.cancelled = true;
    }

    public static void cancelForPlayer(MinecraftServer server, UUID playerUuid) {
        UltimateCinematicInstance inst = ACTIVE.remove(playerUuid);
        if (inst == null) return;
        inst.cancel(server);
        ServerWorld world = server.getWorld(inst.dimension);
        if (world != null) broadcastSync(world, inst, 3);
    }

    public static void cancelAll(MinecraftServer server) {
        for (UUID id : ACTIVE.keySet().toArray(new UUID[0])) {
            cancelForPlayer(server, id);
        }
    }

    public static void cleanupAll(MinecraftServer server) {
        cancelAll(server);
    }

    public static void syncActiveToLateJoiner(ServerPlayerEntity joiner) {
        String dim = joiner.getServerWorld().getRegistryKey().getValue().toString();
        for (UltimateCinematicInstance inst : ACTIVE.values()) {
            if (!inst.dimension.getValue().toString().equals(dim)) continue;
            if (joiner.getPos().squaredDistanceTo(inst.originPos) <= 1800.0 * 1800.0) {
                ServerPlayNetworking.send(joiner, toPayload(inst, 1));
            }
        }
    }

    public static void tick(MinecraftServer server) {
        Iterator<Map.Entry<UUID, UltimateCinematicInstance>> it = ACTIVE.entrySet().iterator();
        while (it.hasNext()) {
            UltimateCinematicInstance inst = it.next().getValue();
            inst.tick(server);
            if (inst.completed || inst.cancelled) {
                ServerWorld world = server.getWorld(inst.dimension);
                if (world != null) {
                    broadcastSync(world, inst, inst.completed ? 2 : 3);
                }
                it.remove();
            } else if (inst.elapsedTicks % 20 == 0) {
                // Periodic lightweight heartbeat sync for multiplayer consistency
                ServerWorld world = server.getWorld(inst.dimension);
                if (world != null) {
                    broadcastSync(world, inst, 1);
                }
            }
        }
    }

    private static ModPayloads.SyncUltimateStatePayload toPayload(UltimateCinematicInstance inst, int stateCode) {
        return new ModPayloads.SyncUltimateStatePayload(
            inst.casterUuid,
            inst.dimension.getValue().toString(),
            inst.originPos.x, inst.originPos.y, inst.originPos.z,
            inst.casterYaw,
            inst.elapsedTicks,
            inst.randomSeed,
            stateCode,
            inst.previewMode
        );
    }

    private static void broadcastSync(ServerWorld world, UltimateCinematicInstance inst, int stateCode) {
        ModPayloads.SyncUltimateStatePayload payload = toPayload(inst, stateCode);
        double maxDistSq = 1800.0 * 1800.0;
        for (ServerPlayerEntity p : world.getPlayers()) {
            if (p.squaredDistanceTo(inst.originPos) <= maxDistSq || p.getUuid().equals(inst.casterUuid)) {
                ServerPlayNetworking.send(p, payload);
            }
        }
    }
}
