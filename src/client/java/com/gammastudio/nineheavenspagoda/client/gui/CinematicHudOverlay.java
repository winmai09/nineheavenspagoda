package com.gammastudio.nineheavenspagoda.client.gui;

import com.gammastudio.nineheavenspagoda.client.cinematic.CinematicCameraController;
import com.gammastudio.nineheavenspagoda.command.PagodaCommands;
import com.gammastudio.nineheavenspagoda.config.ModConfig;
import com.gammastudio.nineheavenspagoda.util.PagodaData;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

public final class CinematicHudOverlay {
    private static int cachedEnergy = -1;

    private CinematicHudOverlay() {}

    public static void setCachedEnergy(int energy) {
        cachedEnergy = energy;
    }

    public static void render(DrawContext ctx, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden) return;

        int sw = ctx.getScaledWindowWidth();
        int sh = ctx.getScaledWindowHeight();
        TextRenderer tr = client.textRenderer;

        if (CinematicCameraController.isActive()) {
            renderCinematicOverlay(ctx, tr, sw, sh, CinematicCameraController.getElapsedSeconds());
            return;
        }

        // Compact golden Spiritual Energy indicator strictly while holding the artifact
        ItemStack held = PagodaData.findHeldPagoda(client.player);
        if (held.isEmpty()) {
            cachedEnergy = -1;
            return;
        }
        int energy = cachedEnergy >= 0 ? cachedEnergy : PagodaData.getEnergy(held);
        int barW = 116;
        int barH = 7;
        int x = (sw - barW) / 2;
        int y = sh - 54;

        ctx.fill(x - 2, y - 2, x + barW + 2, y + barH + 2, 0xAA160C24);
        ctx.drawBorder(x - 2, y - 2, barW + 4, barH + 4, energy >= 100 ? 0xFFFFD859 : 0xFFC59632);
        int fillW = Math.round((energy / 100.0f) * barW);
        int fillColor = energy >= 100 ? 0xFFFFE066 : 0xFFD99A26;
        ctx.fill(x, y, x + fillW, y + barH, fillColor);

        String label = energy >= 100 ? "100 / 100 ★" : energy + " / 100";
        ctx.drawCenteredTextWithShadow(tr, Text.literal(label), sw / 2, y - 11, 0xFFFFDF7A);
    }

    public static void renderCinematicOverlay(DrawContext ctx, TextRenderer tr, int sw, int sh, float seconds) {
        // Sleek cinematic letterbox bars
        int bar = Math.round(sh * 0.09f);
        ctx.fill(0, 0, sw, bar, 0xDD080410);
        ctx.fill(0, sh - bar, sw, sh, 0xDD080410);

        // Title reveal early in Phase 4
        if (seconds >= 22.0f && seconds <= 26.5f) {
            Text title = Text.translatable("hud.nineheavenspagoda.ultimate_title");
            ctx.drawCenteredTextWithShadow(tr, title, sw / 2, bar + 14, 0xFFFFDC6C);
        }

        // Phase 5 Thai/English decree subtitles synced precisely with "ผนึก!" climax
        if (ModConfig.get().showThaiSubtitles) {
            String subKey = null;
            if (seconds >= 31.0f && seconds < 33.1f) subKey = "subtitle.nineheavenspagoda.seal_1";
            else if (seconds >= 33.1f && seconds < 36.1f) subKey = "subtitle.nineheavenspagoda.seal_2";
            else if (seconds >= 36.1f && seconds < 38.4f) subKey = "subtitle.nineheavenspagoda.seal_3";
            if (subKey != null) {
                Text line = Text.translatable(subKey);
                ctx.drawCenteredTextWithShadow(tr, line, sw / 2, sh - bar - 20,
                    "subtitle.nineheavenspagoda.seal_3".equals(subKey) ? 0xFFFFF09E : 0xFFFFD86B);
            }
        }

        // Hold ESC (1s) skip hint & progress bar
        if (ModConfig.get().allowSkipCinematic) {
            float prog = CinematicCameraController.getEscSkipProgress();
            Text hint = Text.translatable("hud.nineheavenspagoda.skip_hint");
            int tw = tr.getWidth(hint);
            int hx = sw - tw - 14;
            int hy = sh - bar + (bar - 10) / 2;
            ctx.drawTextWithShadow(tr, hint, hx, hy, prog > 0.01f ? 0xFFFFDF6E : 0xAAFFFFFF);
            if (prog > 0.01f) {
                ctx.fill(hx, hy + 11, hx + Math.round(tw * prog), hy + 13, 0xFFFFD859);
            }
        }

        // Optional brief golden flash at 36.35s (softened when reducedFlashMode is enabled)
        if (!ModConfig.get().reducedFlashMode && seconds >= 36.3f && seconds <= 36.85f) {
            float alpha = 1.0f - (seconds - 36.3f) / 0.55f;
            int a = Math.min(115, Math.round(alpha * alpha * 115));
            ctx.fill(0, 0, sw, sh, (a << 24) | 0xFFF3C4);
        }

        if (PagodaCommands.isDebugEnabled()) {
            ctx.drawTextWithShadow(tr,
                Text.literal(String.format("NHP %.2fs | Preset: %s", seconds, ModConfig.get().graphicsPreset)),
                8, bar + 6, 0xFFD9B8FF);
        }
    }
}
