package com.gammastudio.nineheavenspagoda.util;

import com.gammastudio.nineheavenspagoda.item.NineHeavensPagodaItem;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;

import java.util.ArrayList;
import java.util.List;

public final class PagodaData {
    public static final int MAX_ENERGY = 100;
    public static final int MAX_CAPTURED_MOBS = 9;

    private static final String KEY_ENERGY = "SpiritualEnergy";
    private static final String KEY_CAPTURED = "CapturedMobs";
    private static final String KEY_ULT_CD = "UltimateCooldownEnd";
    private static final String KEY_SUPP_CD = "SuppressionCooldownEnd";
    private static final String KEY_BARR_CD = "BarrierCooldownEnd";

    private PagodaData() {}

    public static NbtCompound getTag(ItemStack stack) {
        return stack.getOrDefault(DataComponentTypes.CUSTOM_DATA, NbtComponent.DEFAULT).copyNbt();
    }

    public static void setTag(ItemStack stack, NbtCompound nbt) {
        stack.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(nbt));
    }

    public static int getEnergy(ItemStack stack) {
        return Math.max(0, Math.min(MAX_ENERGY, getTag(stack).getInt(KEY_ENERGY)));
    }

    public static void setEnergy(ItemStack stack, int energy) {
        NbtCompound nbt = getTag(stack);
        nbt.putInt(KEY_ENERGY, Math.max(0, Math.min(MAX_ENERGY, energy)));
        setTag(stack, nbt);
    }

    public static int addEnergy(ItemStack stack, int delta) {
        int next = Math.max(0, Math.min(MAX_ENERGY, getEnergy(stack) + delta));
        setEnergy(stack, next);
        return next;
    }

    public static long getCooldownEnd(ItemStack stack, String key) {
        return getTag(stack).getLong(key);
    }

    public static void setCooldownEnd(ItemStack stack, String key, long endTick) {
        NbtCompound nbt = getTag(stack);
        nbt.putLong(key, endTick);
        setTag(stack, nbt);
    }

    public static long getUltimateCooldownEnd(ItemStack stack) { return getCooldownEnd(stack, KEY_ULT_CD); }
    public static void setUltimateCooldownEnd(ItemStack stack, long end) { setCooldownEnd(stack, KEY_ULT_CD, end); }
    public static long getSuppressionCooldownEnd(ItemStack stack) { return getCooldownEnd(stack, KEY_SUPP_CD); }
    public static void setSuppressionCooldownEnd(ItemStack stack, long end) { setCooldownEnd(stack, KEY_SUPP_CD, end); }
    public static long getBarrierCooldownEnd(ItemStack stack) { return getCooldownEnd(stack, KEY_BARR_CD); }
    public static void setBarrierCooldownEnd(ItemStack stack, long end) { setCooldownEnd(stack, KEY_BARR_CD, end); }

    public static void resetAllCooldowns(ItemStack stack) {
        NbtCompound nbt = getTag(stack);
        nbt.putLong(KEY_ULT_CD, 0L);
        nbt.putLong(KEY_SUPP_CD, 0L);
        nbt.putLong(KEY_BARR_CD, 0L);
        setTag(stack, nbt);
    }

    public static List<NbtCompound> getCapturedMobs(ItemStack stack) {
        List<NbtCompound> list = new ArrayList<>();
        NbtCompound nbt = getTag(stack);
        NbtList nbtList = nbt.getList(KEY_CAPTURED, NbtElement.COMPOUND_TYPE);
        for (int i = 0; i < Math.min(MAX_CAPTURED_MOBS, nbtList.size()); i++) {
            list.add(nbtList.getCompound(i).copy());
        }
        return list;
    }

    public static int getCapturedCount(ItemStack stack) {
        return getTag(stack).getList(KEY_CAPTURED, NbtElement.COMPOUND_TYPE).size();
    }

    public static boolean addCapturedMob(ItemStack stack, NbtCompound entityNbt) {
        NbtCompound nbt = getTag(stack);
        NbtList list = nbt.getList(KEY_CAPTURED, NbtElement.COMPOUND_TYPE);
        if (list.size() >= MAX_CAPTURED_MOBS) return false;
        // Strip unique world-bound keys to prevent duplication or teleport glitches
        NbtCompound clean = entityNbt.copy();
        clean.remove("UUID");
        clean.remove("Pos");
        clean.remove("Motion");
        clean.remove("Rotation");
        clean.remove("Dimension");
        clean.remove("PortalCooldown");
        clean.remove("Leash");
        list.add(clean);
        nbt.put(KEY_CAPTURED, list);
        setTag(stack, nbt);
        return true;
    }

    public static NbtCompound popCapturedMob(ItemStack stack, int index) {
        NbtCompound nbt = getTag(stack);
        NbtList list = nbt.getList(KEY_CAPTURED, NbtElement.COMPOUND_TYPE);
        if (index < 0 || index >= list.size()) return null;
        NbtCompound removed = list.getCompound(index).copy();
        list.remove(index);
        nbt.put(KEY_CAPTURED, list);
        setTag(stack, nbt);
        return removed;
    }

    public static List<NbtCompound> clearCapturedMobs(ItemStack stack) {
        NbtCompound nbt = getTag(stack);
        NbtList list = nbt.getList(KEY_CAPTURED, NbtElement.COMPOUND_TYPE);
        List<NbtCompound> result = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            result.add(list.getCompound(i).copy());
        }
        nbt.put(KEY_CAPTURED, new NbtList());
        setTag(stack, nbt);
        return result;
    }

    public static ItemStack findHeldPagoda(PlayerEntity player) {
        if (player.getMainHandStack().getItem() instanceof NineHeavensPagodaItem) return player.getMainHandStack();
        if (player.getOffHandStack().getItem() instanceof NineHeavensPagodaItem) return player.getOffHandStack();
        return ItemStack.EMPTY;
    }
}
