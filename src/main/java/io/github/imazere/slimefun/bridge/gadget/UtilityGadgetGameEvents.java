package io.github.imazere.slimefun.bridge.gadget;

import java.util.Optional;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.bridge.inventory.LogicalItemStackBridge;
import net.minecraft.util.Prediction;

/** Portable dustbin, tape measure, pickaxe of containment (upstream gadget behaviours). */
@EventBusSubscriber(modid = Slimefun.MOD_ID)
public final class UtilityGadgetGameEvents {
    private UtilityGadgetGameEvents() {}

    @SubscribeEvent
    public static void onUseItem(PlayerInteractEvent.RightClickItem event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        Player player = event.getEntity();
        ItemStack stack = event.getItemStack();
        Optional<String> path = slimefunPath(stack);
        if (path.isEmpty()) {
            return;
        }
        switch (path.get()) {
            case "portable_dustbin" -> {
                discardInventoryTrash(player);
                consumeOne(player, stack, event.getHand());
                event.setCanceled(true);
            }
            case "tape_measure" -> {
                measureToCursor(player);
                event.setCanceled(true);
            }
            case "pickaxe_of_containment" -> {
                vacuumNearbyItems(player);
                consumeOne(player, stack, event.getHand());
                event.setCanceled(true);
            }
            default -> {}
        }
    }

    private static void discardInventoryTrash(Player player) {
        int removed = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack slot = player.getInventory().getItem(i);
            if (slot.isEmpty()) {
                continue;
            }
            if (isJunk(slot)) {
                player.getInventory().setItem(i, ItemStack.EMPTY);
                removed++;
            }
        }
        player.sendSystemMessage(Component.literal("§7Dustbin: discarded §f" + removed + "§7 junk stacks."));
    }

    private static boolean isJunk(ItemStack stack) {
        return stack.is(net.minecraft.world.item.Items.ROTTEN_FLESH)
                || stack.is(net.minecraft.world.item.Items.POISONOUS_POTATO)
                || stack.is(net.minecraft.world.item.Items.SPIDER_EYE)
                || stack.is(net.minecraft.world.item.Items.BONE)
                || stack.is(net.minecraft.world.item.Items.STRING)
                || LogicalItemStackBridge.fromItemStack(stack)
                        .slimefunId()
                        .map(SlimefunItemId::path)
                        .filter(p -> p.endsWith("_dust") && stack.getCount() == 1)
                        .isPresent();
    }

    private static void measureToCursor(Player player) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 end = eye.add(look.scale(64));
        var hit = player.level().clip(new net.minecraft.world.level.ClipContext(
                eye, end, net.minecraft.world.level.ClipContext.Block.OUTLINE, net.minecraft.world.level.ClipContext.Fluid.NONE, player));
        double dist = hit.getLocation().distanceTo(eye);
        player.sendSystemMessage(Component.literal("§eTape: §f" + String.format("%.1f", dist) + " §7blocks"));
    }

    private static void vacuumNearbyItems(Player player) {
        AABB box = player.getBoundingBox().inflate(6);
        int picked = 0;
        for (ItemEntity entity : player.level().getEntitiesOfClass(ItemEntity.class, box)) {
            if (!entity.isAlive()) {
                continue;
            }
            ItemStack remain = entity.getItem();
            if (remain.isEmpty()) {
                continue;
            }
            if (!player.getInventory().add(remain)) {
                player.drop(remain, false, Prediction.PREDICTED);
            }
            entity.discard();
            picked++;
        }
        player.sendSystemMessage(Component.literal("§aContainment: vacuumed §f" + picked + "§a item entities."));
    }

    private static void consumeOne(Player player, ItemStack stack, InteractionHand hand) {
        if (!(player instanceof ServerPlayer)) {
            return;
        }
        if (stack.getCount() <= 1) {
            player.setItemInHand(hand, ItemStack.EMPTY);
        } else {
            stack.shrink(1);
        }
    }

    private static Optional<String> slimefunPath(ItemStack stack) {
        return LogicalItemStackBridge.fromItemStack(stack).slimefunId().map(SlimefunItemId::path);
    }
}