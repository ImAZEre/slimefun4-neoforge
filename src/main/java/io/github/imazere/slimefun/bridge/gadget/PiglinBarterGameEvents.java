package io.github.imazere.slimefun.bridge.gadget;

import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.util.Prediction;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SignBlockEntity;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.bridge.inventory.LogicalItemStackBridge;

/** Vanilla piglin barter loot injection + strange nether goo interactions. */
@EventBusSubscriber(modid = Slimefun.MOD_ID)
public final class PiglinBarterGameEvents {
    private static final int GOO_BARTER_CHANCE_PERCENT = 7;

    private PiglinBarterGameEvents() {}

    /** Upstream {@code PiglinListener} replaces a piglin barter drop with goo on a 7% roll. */
    @SubscribeEvent
    public static void onPiglinBarterDrop(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof ItemEntity itemEntity)) {
            return;
        }
        if (!(itemEntity.getOwner() instanceof Piglin)) {
            return;
        }
        if (ThreadLocalRandom.current().nextInt(100) >= GOO_BARTER_CHANCE_PERCENT) {
            return;
        }
        ItemStack goo = LogicalItemStackBridge.toItemStack(
                LogicalItemStack.ofSlimefun(SlimefunItemId.parse("slimefun:strange_nether_goo"), 1));
        if (!goo.isEmpty()) {
            itemEntity.setItem(goo);
        }
    }

    @SubscribeEvent
    public static void onUseGoldOnPiglinHead(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        if (!event.getLevel().getBlockState(event.getPos()).is(Blocks.PIGLIN_HEAD)) {
            return;
        }
        Player player = event.getEntity();
        ItemStack stack = event.getItemStack();
        boolean vanillaGold = stack.is(Items.GOLD_INGOT);
        Optional<SlimefunItemId> id = LogicalItemStackBridge.fromItemStack(stack).slimefunId();
        if (!vanillaGold && (id.isEmpty() || !id.get().path().startsWith("gold_"))) {
            return;
        }
        if (!vanillaGold) {
            stack.shrink(1);
            event.setCanceled(true);
        }
        if (ThreadLocalRandom.current().nextInt(100) < GOO_BARTER_CHANCE_PERCENT) {
            ItemStack goo =
                    LogicalItemStackBridge.toItemStack(
                            LogicalItemStack.ofSlimefun(
                                    SlimefunItemId.parse("slimefun:strange_nether_goo"), 1));
            if (!goo.isEmpty()) {
                player.drop(goo, false, Prediction.PREDICTED);
            }
        }
    }

    @SubscribeEvent
    public static void onUseGold(PlayerInteractEvent.RightClickItem event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) {
            return;
        }
        ItemStack stack = event.getItemStack();
        boolean vanillaGold = stack.is(Items.GOLD_INGOT);
        Optional<SlimefunItemId> id = LogicalItemStackBridge.fromItemStack(stack).slimefunId();
        if (!vanillaGold && (id.isEmpty() || !id.get().path().startsWith("gold_"))) {
            return;
        }
        AABB box = player.getBoundingBox().inflate(8.0);
        boolean piglinNearby =
                !player.level().getEntitiesOfClass(Piglin.class, box, p -> !p.isBaby()).isEmpty();
        if (!piglinNearby) {
            return;
        }
        if (!vanillaGold) {
            stack.shrink(1);
            event.setCanceled(true);
        }
        if (ThreadLocalRandom.current().nextInt(100) < GOO_BARTER_CHANCE_PERCENT) {
            ItemStack goo =
                    LogicalItemStackBridge.toItemStack(
                            LogicalItemStack.ofSlimefun(
                                    SlimefunItemId.parse("slimefun:strange_nether_goo"), 1));
            if (!goo.isEmpty()) {
                player.drop(goo, false, Prediction.PREDICTED);
            }
        }
    }

    @SubscribeEvent
    public static void onGooEntity(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        Optional<SlimefunItemId> id = LogicalItemStackBridge.fromItemStack(event.getItemStack()).slimefunId();
        if (id.filter(i -> "strange_nether_goo".equals(i.path())).isEmpty()) {
            return;
        }
        Identifier entityKey = BuiltInRegistries.ENTITY_TYPE.getKey(event.getTarget().getType());
        if (entityKey != null
                && "minecraft:sheep".equals(entityKey.toString())
                && event.getTarget() instanceof net.minecraft.world.entity.animal.sheep.Sheep sheep) {
            if (sheep.hasCustomName()) {
                event.setCanceled(true);
                return;
            }
            sheep.setColor(DyeColor.PURPLE);
            sheep.setCustomName(Component.literal("Tainted Sheep"));
            sheep.setCustomNameVisible(true);
            sheep.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                    net.minecraft.world.effect.MobEffects.POISON, 60, 2));
            event.getItemStack().shrink(1);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onGooSign(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        Optional<SlimefunItemId> id = LogicalItemStackBridge.fromItemStack(event.getItemStack()).slimefunId();
        if (id.filter(i -> "strange_nether_goo".equals(i.path())).isEmpty()) {
            return;
        }
        if (event.getLevel().getBlockEntity(event.getPos()) instanceof SignBlockEntity) {
            event.setCanceled(true);
        }
    }
}