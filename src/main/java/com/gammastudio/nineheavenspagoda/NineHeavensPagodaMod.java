package com.gammastudio.nineheavenspagoda;

import com.gammastudio.nineheavenspagoda.ability.AbilityManager;
import com.gammastudio.nineheavenspagoda.cinematic.UltimateManager;
import com.gammastudio.nineheavenspagoda.command.PagodaCommands;
import com.gammastudio.nineheavenspagoda.config.ModConfig;
import com.gammastudio.nineheavenspagoda.item.NineHeavensPagodaItem;
import com.gammastudio.nineheavenspagoda.network.ModPayloads;
import com.gammastudio.nineheavenspagoda.registry.ModItemGroups;
import com.gammastudio.nineheavenspagoda.registry.ModItems;
import com.gammastudio.nineheavenspagoda.sound.ModSounds;
import com.gammastudio.nineheavenspagoda.util.EntityFilter;
import com.gammastudio.nineheavenspagoda.util.PagodaData;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.ResourcePackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.TypedActionResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class NineHeavensPagodaMod implements ModInitializer {
    public static final String MOD_ID = "nineheavenspagoda";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        LOGGER.info("Initializing Nine Heavens Pagoda (GAMMA STUDIO) v1.0.0");

        ModConfig.load();
        ModSounds.register();
        ModItems.register();
        ModItemGroups.register();
        ModPayloads.registerPayloadTypes();

        // Register optional built-in server-friendly alternative recipe datapack (no Dragon Egg)
        FabricLoader.getInstance().getModContainer(MOD_ID).ifPresent(container -> {
            ResourcePackActivationType activation = ModConfig.get().enableAlternativeRecipe
                ? ResourcePackActivationType.DEFAULT_ENABLED
                : ResourcePackActivationType.NORMAL;
            ResourceManagerHelper.registerBuiltinResourcePack(
                Identifier.of(MOD_ID, "alt_recipe"),
                container,
                Text.literal("Nine Heavens Pagoda - Alternative Recipe"),
                activation
            );
        });

        registerServerNetworking();
        registerGameplayEvents();
        CommandRegistrationCallback.EVENT.register(PagodaCommands::register);
    }

    private void registerServerNetworking() {
        ServerPlayNetworking.registerGlobalReceiver(ModPayloads.ActivateUltimatePayload.ID, (payload, context) -> {
            ServerPlayerEntity player = context.player();
            context.server().execute(() -> UltimateManager.tryActivateUltimate(player, false, 0));
        });

        ServerPlayNetworking.registerGlobalReceiver(ModPayloads.DivineSuppressionPayload.ID, (payload, context) -> {
            ServerPlayerEntity player = context.player();
            context.server().execute(() -> {
                if (UltimateManager.isCasting(player.getUuid())) return;
                AbilityManager.triggerDivineSuppression(player);
            });
        });

        ServerPlayNetworking.registerGlobalReceiver(ModPayloads.HeavenlyBarrierPayload.ID, (payload, context) -> {
            ServerPlayerEntity player = context.player();
            context.server().execute(() -> {
                if (UltimateManager.isCasting(player.getUuid())) return;
                AbilityManager.triggerHeavenlyBarrier(player);
            });
        });

        ServerPlayNetworking.registerGlobalReceiver(ModPayloads.CaptureOrGuiPayload.ID, (payload, context) -> {
            ServerPlayerEntity player = context.player();
            context.server().execute(() -> {
                if (UltimateManager.isCasting(player.getUuid())) return;
                AbilityManager.handleShiftRightClick(player, payload.targetEntityId());
            });
        });

        ServerPlayNetworking.registerGlobalReceiver(ModPayloads.ReleaseCapturedMobPayload.ID, (payload, context) -> {
            ServerPlayerEntity player = context.player();
            context.server().execute(() -> {
                if (UltimateManager.isCasting(player.getUuid())) return;
                if (payload.releaseAll()) {
                    AbilityManager.releaseAllCapturedMobs(player);
                } else {
                    AbilityManager.releaseCapturedMob(player, payload.slotIndex());
                }
            });
        });

        ServerPlayNetworking.registerGlobalReceiver(ModPayloads.SkipCinematicPayload.ID, (payload, context) -> {
            ServerPlayerEntity player = context.player();
            context.server().execute(() -> UltimateManager.skipForPlayer(player));
        });
    }

    private void registerGameplayEvents() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            AbilityManager.tick(server);
            UltimateManager.tick(server);
        });

        // Award spiritual energy on kills while carrying or holding the artifact
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, damageSource) -> {
            if (damageSource.getAttacker() instanceof ServerPlayerEntity player
                && !UltimateManager.isCasting(player.getUuid())) {
                ItemStack pagoda = PagodaData.findHeldPagoda(player);
                if (pagoda.isEmpty()) return;
                int gain = EntityFilter.energyForKill(entity);
                if (gain > 0) {
                    int updated = PagodaData.addEnergy(pagoda, gain);
                    ServerPlayNetworking.send(player, new ModPayloads.SyncEnergyPayload(updated));
                }
            }
            if (entity instanceof ServerPlayerEntity deadPlayer) {
                if (deadPlayer.getServer() != null) UltimateManager.cancelForPlayer(deadPlayer.getServer(), deadPlayer.getUuid());
            }
        });

        // Block ordinary damage to casting players
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (entity instanceof ServerPlayerEntity player && UltimateManager.isCasting(player.getUuid())) {
                return false;
            }
            return true;
        });

        // Recovery hooks for disconnect, world change, join, shutdown
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
            UltimateManager.cancelForPlayer(server, handler.player.getUuid()));

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
            UltimateManager.syncActiveToLateJoiner(handler.player));

        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, origin, destination) ->
            if (player.getServer() != null) UltimateManager.cancelForPlayer(player.getServer(), player.getUuid()));

        ServerLifecycleEvents.SERVER_STOPPING.register(UltimateManager::cleanupAll);

        // Server-side block of attacks & interactions during active ultimate cinematic
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (UltimateManager.isCasting(player.getUuid())) return ActionResult.FAIL;
            return ActionResult.PASS;
        });

        AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) -> {
            if (UltimateManager.isCasting(player.getUuid())) return ActionResult.FAIL;
            return ActionResult.PASS;
        });

        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (UltimateManager.isCasting(player.getUuid())) return ActionResult.FAIL;
            return ActionResult.PASS;
        });

        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (UltimateManager.isCasting(player.getUuid())) return ActionResult.FAIL;
            if (!world.isClient() && player.isSneaking()
                && player.getStackInHand(hand).getItem() instanceof NineHeavensPagodaItem
                && entity instanceof LivingEntity living && player instanceof ServerPlayerEntity sp) {
                AbilityManager.tryCaptureEntity(sp, living);
                return ActionResult.SUCCESS;
            }
            return ActionResult.PASS;
        });

        UseItemCallback.EVENT.register((player, world, hand) -> {
            if (UltimateManager.isCasting(player.getUuid())) {
                return TypedActionResult.fail(player.getStackInHand(hand));
            }
            return TypedActionResult.pass(player.getStackInHand(hand));
        });
    }

    public static Identifier id(String path) {
        return Identifier.of(MOD_ID, path);
    }
}
