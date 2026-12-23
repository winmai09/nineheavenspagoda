package com.gammastudio.nineheavenspagoda.registry;

import com.gammastudio.nineheavenspagoda.NineHeavensPagodaMod;
import com.gammastudio.nineheavenspagoda.item.NineHeavensPagodaItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

public final class ModItems {
    public static final Item NINE_HEAVENS_PAGODA = Registry.register(
        Registries.ITEM,
        NineHeavensPagodaMod.id("nine_heavens_pagoda"),
        new NineHeavensPagodaItem(new Item.Settings())
    );

    private ModItems() {}

    public static void register() {
        // Static initializer registers items
    }
}
