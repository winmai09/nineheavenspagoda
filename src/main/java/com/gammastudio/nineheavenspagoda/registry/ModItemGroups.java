package com.gammastudio.nineheavenspagoda.registry;

import com.gammastudio.nineheavenspagoda.NineHeavensPagodaMod;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.text.Text;

public final class ModItemGroups {
    public static final ItemGroup MAIN = Registry.register(
        Registries.ITEM_GROUP,
        NineHeavensPagodaMod.id("main"),
        FabricItemGroup.builder()
            .icon(() -> new ItemStack(ModItems.NINE_HEAVENS_PAGODA))
            .displayName(Text.translatable("itemGroup.nineheavenspagoda.main"))
            .entries((displayContext, entries) -> entries.add(ModItems.NINE_HEAVENS_PAGODA))
            .build()
    );

    private ModItemGroups() {}

    public static void register() {}
}
