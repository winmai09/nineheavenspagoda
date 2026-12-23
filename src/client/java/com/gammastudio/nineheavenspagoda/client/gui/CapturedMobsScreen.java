package com.gammastudio.nineheavenspagoda.client.gui;

import com.gammastudio.nineheavenspagoda.network.ModPayloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

public class CapturedMobsScreen extends Screen {
    private final List<MobEntry> entries = new ArrayList<>();

    private record MobEntry(String name, String id, float hp) {}

    public CapturedMobsScreen(NbtCompound wrapper) {
        super(Text.translatable("gui.nineheavenspagoda.captured.title"));
        NbtList list = wrapper.getList("Mobs", NbtElement.COMPOUND_TYPE);
        for (int i = 0; i < Math.min(9, list.size()); i++) {
            NbtCompound tag = list.getCompound(i);
            String name = tag.getString("DisplayNameCache");
            String id = tag.getString("id");
            float hp = tag.getFloat("HealthCache");
            entries.add(new MobEntry(name.isEmpty() ? id : name, id, hp));
        }
    }

    @Override
    protected void init() {
        int panelW = 280;
        int startX = (width - panelW) / 2;
        int startY = Math.max(36, (height - 220) / 2);

        for (int i = 0; i < 9; i++) {
            int rowY = startY + 26 + i * 20;
            if (i < entries.size()) {
                final int slot = i;
                addDrawableChild(ButtonWidget.builder(Text.translatable("gui.nineheavenspagoda.captured.release"), btn -> {
                    ClientPlayNetworking.send(new ModPayloads.ReleaseCapturedMobPayload(slot, false));
                    close();
                }).dimensions(startX + panelW - 64, rowY - 2, 56, 16).build());
            }
        }

        if (!entries.isEmpty()) {
            addDrawableChild(ButtonWidget.builder(Text.translatable("gui.nineheavenspagoda.captured.release_all"), btn -> {
                ClientPlayNetworking.send(new ModPayloads.ReleaseCapturedMobPayload(-1, true));
                close();
            }).dimensions((width - 110) / 2, startY + 214, 110, 20).build());
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);

        int panelW = 280;
        int panelH = 242;
        int startX = (width - panelW) / 2;
        int startY = Math.max(36, (height - 220) / 2);

        context.fill(startX - 4, startY - 4, startX + panelW + 4, startY + panelH + 4, 0xE6160B24);
        context.drawBorder(startX - 4, startY - 4, panelW + 8, panelH + 8, 0xFFD9A638);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, startY + 8, 0xFFFFDA66);

        for (int i = 0; i < 9; i++) {
            int rowY = startY + 26 + i * 20;
            context.fill(startX + 6, rowY - 2, startX + panelW - 6, rowY + 14, i % 2 == 0 ? 0x5529183F : 0x551F1230);
            if (i < entries.size()) {
                MobEntry e = entries.get(i);
                String txt = String.format("%d. %s (%.0f HP)", i + 1, e.name(), e.hp());
                context.drawTextWithShadow(textRenderer, Text.literal(txt), startX + 12, rowY + 2, 0xFFFFEEBD);
            } else {
                context.drawTextWithShadow(textRenderer,
                    Text.literal((i + 1) + ". ").append(Text.translatable("gui.nineheavenspagoda.captured.empty")),
                    startX + 12, rowY + 2, 0x88B8A2D4);
            }
        }

        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
