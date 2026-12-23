package com.gammastudio.nineheavenspagoda.client;

import com.gammastudio.nineheavenspagoda.client.cinematic.CinematicCameraController;
import com.gammastudio.nineheavenspagoda.client.cinematic.CinematicPoseHelper;
import com.gammastudio.nineheavenspagoda.client.gui.CapturedMobsScreen;
import com.gammastudio.nineheavenspagoda.client.gui.CinematicHudOverlay;
import com.gammastudio.nineheavenspagoda.client.input.PagodaInputHandler;
import com.gammastudio.nineheavenspagoda.client.render.NineHeavensPagodaItemRenderer;
import com.gammastudio.nineheavenspagoda.client.render.PagodaWorldRenderer;
import com.gammastudio.nineheavenspagoda.item.NineHeavensPagodaItem;
import com.gammastudio.nineheavenspagoda.network.ModPayloads;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.render.item.BuiltinModelItemRenderer;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;

public class NineHeavensPagodaClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        // Connect GeckoLib item renderer exclusively on client side
        NineHeavensPagodaItem.clientRendererHook = consumer -> consumer.accept(new GeoRenderProvider() {
            private NineHeavensPagodaItemRenderer renderer;

            @Override
            public BuiltinModelItemRenderer getGeoItemRenderer() {
                if (this.renderer == null) {
                    this.renderer = new NineHeavensPagodaItemRenderer();
                }
                return this.renderer;
            }
        });

        registerClientNetworking();

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            PagodaInputHandler.tick(client);
            CinematicCameraController.tick(client);
            PagodaWorldRenderer.tick(client);
        });

        WorldRenderEvents.AFTER_TRANSLUCENT.register(PagodaWorldRenderer::render);
        HudRenderCallback.EVENT.register(CinematicHudOverlay::render);

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            CinematicCameraController.forceReset();
            CinematicPoseHelper.clearAll();
            PagodaWorldRenderer.clearAll();
        });
    }

    private void registerClientNetworking() {
        ClientPlayNetworking.registerGlobalReceiver(ModPayloads.SyncUltimateStatePayload.ID, (payload, context) ->
            context.client().execute(() -> {
                CinematicCameraController.handleSyncPayload(context.client(), payload);
                PagodaWorldRenderer.handleSyncPayload(payload);
            }));

        ClientPlayNetworking.registerGlobalReceiver(ModPayloads.SuppressionEffectPayload.ID, (payload, context) ->
            context.client().execute(() -> PagodaWorldRenderer.addSuppressionEffect(payload)));

        ClientPlayNetworking.registerGlobalReceiver(ModPayloads.BarrierEffectPayload.ID, (payload, context) ->
            context.client().execute(() -> PagodaWorldRenderer.addBarrierEffect(payload)));

        ClientPlayNetworking.registerGlobalReceiver(ModPayloads.OpenCaptureGuiPayload.ID, (payload, context) ->
            context.client().execute(() -> context.client().setScreen(new CapturedMobsScreen(payload.capturedListNbt()))));

        ClientPlayNetworking.registerGlobalReceiver(ModPayloads.SyncEnergyPayload.ID, (payload, context) ->
            context.client().execute(() -> CinematicHudOverlay.setCachedEnergy(payload.energy())));
    }
}
