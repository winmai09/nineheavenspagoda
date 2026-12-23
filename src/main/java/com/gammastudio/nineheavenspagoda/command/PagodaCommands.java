package com.gammastudio.nineheavenspagoda.command;

import com.gammastudio.nineheavenspagoda.cinematic.CinematicPhase;
import com.gammastudio.nineheavenspagoda.cinematic.UltimateManager;
import com.gammastudio.nineheavenspagoda.config.ModConfig;
import com.gammastudio.nineheavenspagoda.network.ModPayloads;
import com.gammastudio.nineheavenspagoda.registry.ModItems;
import com.gammastudio.nineheavenspagoda.util.PagodaData;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.item.ItemStack;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public final class PagodaCommands {
    private static boolean debugEnabled = false;

    private PagodaCommands() {}

    public static boolean isDebugEnabled() {
        return debugEnabled;
    }

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher,
                                CommandRegistryAccess access,
                                CommandManager.RegistrationEnvironment env) {
        dispatcher.register(CommandManager.literal("pagoda")
            .requires(src -> src.hasPermissionLevel(2))

            .then(CommandManager.literal("give").executes(ctx -> {
                ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                ItemStack stack = new ItemStack(ModItems.NINE_HEAVENS_PAGODA);
                PagodaData.setEnergy(stack, 0);
                p.getInventory().insertStack(stack);
                ctx.getSource().sendFeedback(() -> Text.literal("Given Nine Heavens Pagoda to " + p.getName().getString()).formatted(Formatting.GOLD), true);
                return 1;
            }))

            .then(CommandManager.literal("energy")
                .then(CommandManager.literal("set")
                    .then(CommandManager.argument("amount", IntegerArgumentType.integer(0, 100))
                        .executes(ctx -> {
                            ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                            ItemStack stack = PagodaData.findHeldPagoda(p);
                            if (stack.isEmpty()) {
                                ctx.getSource().sendError(Text.literal("Hold the Nine Heavens Pagoda first."));
                                return 0;
                            }
                            int val = IntegerArgumentType.getInteger(ctx, "amount");
                            PagodaData.setEnergy(stack, val);
                            ServerPlayNetworking.send(p, new ModPayloads.SyncEnergyPayload(val));
                            ctx.getSource().sendFeedback(() -> Text.literal("Spiritual Energy set to " + val).formatted(Formatting.GOLD), false);
                            return 1;
                        }))))

            .then(CommandManager.literal("cooldown")
                .then(CommandManager.literal("reset").executes(ctx -> {
                    ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                    ItemStack stack = PagodaData.findHeldPagoda(p);
                    if (stack.isEmpty()) {
                        ctx.getSource().sendError(Text.literal("Hold the Nine Heavens Pagoda first."));
                        return 0;
                    }
                    PagodaData.resetAllCooldowns(stack);
                    ctx.getSource().sendFeedback(() -> Text.literal("All Nine Heavens Pagoda cooldowns reset.").formatted(Formatting.GREEN), false);
                    return 1;
                })))

            .then(CommandManager.literal("ultimate").executes(ctx -> {
                ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                boolean ok = UltimateManager.tryActivateUltimate(p, false, 0);
                return ok ? 1 : 0;
            }))

            .then(CommandManager.literal("preview").executes(ctx -> {
                ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                boolean ok = UltimateManager.tryActivateUltimate(p, true, 0);
                if (ok) {
                    ctx.getSource().sendFeedback(() -> Text.literal("Started 45s Nine Heavens Pagoda preview cinematic.").formatted(Formatting.AQUA), false);
                }
                return ok ? 1 : 0;
            }))

            .then(CommandManager.literal("preview_phase")
                .then(CommandManager.argument("phase", IntegerArgumentType.integer(1, 6))
                    .executes(ctx -> {
                        ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                        int idx = IntegerArgumentType.getInteger(ctx, "phase");
                        CinematicPhase phase = CinematicPhase.fromIndex(idx);
                        UltimateManager.cancelForPlayer(ctx.getSource().getServer(), p.getUuid());
                        boolean ok = UltimateManager.tryActivateUltimate(p, true, phase.startTick);
                        if (ok) {
                            ctx.getSource().sendFeedback(() -> Text.literal("Previewing Phase " + idx + ": " + phase.title).formatted(Formatting.AQUA), false);
                        }
                        return ok ? 1 : 0;
                    })))

            .then(CommandManager.literal("cancel").executes(ctx -> {
                ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                UltimateManager.cancelForPlayer(ctx.getSource().getServer(), p.getUuid());
                ctx.getSource().sendFeedback(() -> Text.literal("Cancelled active Nine Heavens Pagoda cinematic.").formatted(Formatting.YELLOW), false);
                return 1;
            }))

            .then(CommandManager.literal("debug").executes(ctx -> {
                debugEnabled = !debugEnabled;
                ctx.getSource().sendFeedback(() -> Text.literal(
                    "Nine Heavens Pagoda Debug: " + (debugEnabled ? "ON" : "OFF") +
                    " | Active Ultimates: " + UltimateManager.activeCount() +
                    " | Preset: " + ModConfig.get().graphicsPreset).formatted(Formatting.LIGHT_PURPLE), false);
                return 1;
            }))

            .then(CommandManager.literal("reload").executes(ctx -> {
                ModConfig.reload();
                ctx.getSource().sendFeedback(() -> Text.literal("Reloaded Nine Heavens Pagoda config.").formatted(Formatting.GREEN), true);
                return 1;
            }))
        );
    }
}
