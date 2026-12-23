package com.gammastudio.nineheavenspagoda.item;

import com.gammastudio.nineheavenspagoda.ability.AbilityManager;
import com.gammastudio.nineheavenspagoda.util.PagodaData;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.UnbreakableComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Rarity;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.SingletonGeoAnimatable;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.List;
import java.util.function.Consumer;

public class NineHeavensPagodaItem extends Item implements GeoItem {
    private static final RawAnimation HELD_AURA_ANIM =
        RawAnimation.begin().thenLoop("animation.nine_heavens_pagoda.held_aura");

    /**
     * Hook set strictly on the client by NineHeavensPagodaClient so server compilation
     * remains completely free of net.minecraft.client.* classes under split source sets.
     */
    public static Consumer<Consumer<GeoRenderProvider>> clientRendererHook;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public NineHeavensPagodaItem(Settings settings) {
        super(settings
            .maxCount(1)
            .rarity(Rarity.EPIC)
            .fireproof()
            .component(DataComponentTypes.UNBREAKABLE, new UnbreakableComponent(true)));
        SingletonGeoAnimatable.registerSyncedAnimatable(this);
    }

    @Override
    public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
        if (clientRendererHook != null) {
            clientRendererHook.accept(consumer);
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "aura_controller", 0, state -> {
            state.getController().setAnimation(HELD_AURA_ANIM);
            return PlayState.CONTINUE;
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    @Override
    public void inventoryTick(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
        super.inventoryTick(stack, world, entity, slot, selected);
        if (world.isClient() || !(entity instanceof PlayerEntity player)) return;

        boolean held = player.getMainHandStack() == stack || player.getOffHandStack() == stack;
        if (!held) return;

        // PASSIVE — CELESTIAL PROTECTION (Resistance II, Fire Resistance, Slow Falling when falling dangerously)
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 30, 1, true, false, false));
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 30, 0, true, false, false));
        if (player.fallDistance > 4.0f || player.getVelocity().y < -0.55) {
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 30, 0, true, false, false));
        }
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (world.isClient()) {
            return TypedActionResult.success(stack);
        }
        if (user instanceof ServerPlayerEntity sp) {
            if (sp.isSneaking()) {
                AbilityManager.handleShiftRightClick(sp, -1);
            } else {
                AbilityManager.triggerHeavenlyBarrier(sp);
            }
        }
        return TypedActionResult.success(stack);
    }

    @Override
    public ActionResult useOnEntity(ItemStack stack, PlayerEntity user, LivingEntity entity, Hand hand) {
        if (!user.getWorld().isClient() && user.isSneaking() && user instanceof ServerPlayerEntity sp) {
            AbilityManager.tryCaptureEntity(sp, entity);
            return ActionResult.SUCCESS;
        }
        return ActionResult.PASS;
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
        return PagodaData.getEnergy(stack) >= PagodaData.MAX_ENERGY;
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        int energy = PagodaData.getEnergy(stack);
        int captured = PagodaData.getCapturedCount(stack);

        tooltip.add(Text.translatable("tooltip.nineheavenspagoda.subtitle").formatted(Formatting.GOLD, Formatting.ITALIC));
        tooltip.add(Text.translatable("tooltip.nineheavenspagoda.energy", energy)
            .formatted(energy >= PagodaData.MAX_ENERGY ? Formatting.YELLOW : Formatting.AQUA));
        tooltip.add(Text.translatable("tooltip.nineheavenspagoda.captured", captured).formatted(Formatting.LIGHT_PURPLE));
        tooltip.add(Text.translatable("tooltip.nineheavenspagoda.ability_lmb").formatted(Formatting.GRAY));
        tooltip.add(Text.translatable("tooltip.nineheavenspagoda.ability_rmb").formatted(Formatting.GRAY));
        tooltip.add(Text.translatable("tooltip.nineheavenspagoda.ability_shift_rmb").formatted(Formatting.GRAY));
        tooltip.add(Text.translatable("tooltip.nineheavenspagoda.ability_ult").formatted(Formatting.GOLD));
        if (energy >= PagodaData.MAX_ENERGY) {
            tooltip.add(Text.translatable("tooltip.nineheavenspagoda.ult_ready").formatted(Formatting.GOLD, Formatting.BOLD));
        }
    }
}
