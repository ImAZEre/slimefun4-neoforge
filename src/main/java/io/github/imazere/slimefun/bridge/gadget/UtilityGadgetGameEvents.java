package io.github.imazere.slimefun.bridge.gadget;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;

import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.bridge.inventory.LogicalItemStackBridge;

/** Portable dustbin, tape measure, pickaxe of containment, seasonal gifts. */
@EventBusSubscriber(modid = io.github.imazere.slimefun.Slimefun.MOD_ID)
public final class UtilityGadgetGameEvents {
    private record GiftRoll(String slimefunPath, int count) {}

    private static final List<GiftRoll> CHRISTMAS_GIFTS = List.of(
            new GiftRoll("christmas_hot_chocolate", 1),
            new GiftRoll("christmas_chocolate_apple", 4),
            new GiftRoll("christmas_caramel_apple", 4),
            new GiftRoll("christmas_cake", 4),
            new GiftRoll("christmas_cookie", 8),
            new GiftRoll("christmas_present", 1),
            new GiftRoll("christmas_egg_nog", 1),
            new GiftRoll("christmas_milk", 1),
            new GiftRoll("christmas_apple_cider", 1),
            new GiftRoll("christmas_fruit_cake", 4),
            new GiftRoll("christmas_apple_pie", 4));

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
                if (player instanceof ServerPlayer serverPlayer) {
                    openVoidTrash(serverPlayer);
                }
                event.setCanceled(true);
            }
            case "tape_measure" -> {
                measureToCursor(player);
                event.setCanceled(true);
            }
            case "easter_egg" -> {
                openGiftAt(player, player.blockPosition(), net.minecraft.core.Direction.UP, "easter_egg");
                consumeOne(player, stack, event.getHand());
                event.setCanceled(true);
            }
            default -> {}
        }
    }

    @SubscribeEvent
    public static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        Player player = event.getEntity();
        Optional<String> path = slimefunPath(event.getItemStack());
        if (path.isEmpty()) {
            return;
        }
        if ("christmas_present".equals(path.get())) {
            openGiftAt(
                    player,
                    event.getPos(),
                    event.getFace(),
                    path.get());
            consumeOne(player, event.getItemStack(), event.getHand());
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onBreakSpawner(BreakBlockEvent event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        Player player = event.getPlayer();
        Optional<String> tool = slimefunPath(player.getMainHandItem());
        if (tool.filter("pickaxe_of_containment"::equals).isEmpty()) {
            return;
        }
        BlockState state = event.getState();
        if (!state.is(Blocks.SPAWNER)) {
            return;
        }
        event.setCanceled(true);
        if (event.getLevel() instanceof ServerLevel level) {
            SpawnerGadgetGameEvents.dropSpawnerPick(
                    level, event.getPos(), state, "minecraft:zombie", false);
        }
    }

    private static void openVoidTrash(ServerPlayer player) {
        SimpleContainer trash = new SimpleContainer(27);
        player.openMenu(new SimpleMenuProvider(
                (id, inv, p) -> new VoidTrashContainerMenu(id, inv, trash, () -> {}),
                Component.literal("Delete Items")));
    }

    private static void openGiftAt(
            Player player,
            net.minecraft.core.BlockPos clicked,
            net.minecraft.core.Direction face,
            String path) {
        if ("christmas_present".equals(path) && player.level() instanceof ServerLevel level) {
            for (int i = 0; i < 3; i++) {
                var rocket = new net.minecraft.world.entity.projectile.FireworkRocketEntity(
                        level,
                        player.getX(),
                        player.getY() + 1.0,
                        player.getZ(),
                        new ItemStack(Items.FIREWORK_ROCKET));
                level.addFreshEntity(rocket);
            }
        }
        if ("easter_egg".equals(path) && player.level() instanceof ServerLevel level) {
            for (int i = 0; i < 2; i++) {
                var rocket = new net.minecraft.world.entity.projectile.FireworkRocketEntity(
                        level,
                        player.getX(),
                        player.getY() + 1.0,
                        player.getZ(),
                        new ItemStack(Items.FIREWORK_ROCKET));
                level.addFreshEntity(rocket);
            }
        }
        ItemStack reward =
                switch (path) {
                    case "christmas_present" -> rollChristmasGift();
                    default -> rollEasterGift();
                };
        if (!reward.isEmpty() && player.level() instanceof ServerLevel level) {
            var spawn = clicked.relative(face);
            var drop = new net.minecraft.world.entity.item.ItemEntity(
                    level,
                    spawn.getX() + 0.5,
                    spawn.getY() + 0.5,
                    spawn.getZ() + 0.5,
                    reward.copy());
            level.addFreshEntity(drop);
            player.sendSystemMessage(Component.literal("§aYou opened a gift!"));
        }
    }

    private static ItemStack rollChristmasGift() {
        int idx = ThreadLocalRandom.current().nextInt(CHRISTMAS_GIFTS.size() + 1);
        if (idx == CHRISTMAS_GIFTS.size()) {
            return new ItemStack(Items.EMERALD);
        }
        GiftRoll roll = CHRISTMAS_GIFTS.get(idx);
        return slimeStack(roll.slimefunPath(), roll.count());
    }

    private static ItemStack rollEasterGift() {
        return switch (ThreadLocalRandom.current().nextInt(6)) {
            case 0 -> slimeStack("carrot_pie", 4);
            case 1 -> slimeStack("carrot_juice", 1);
            case 2 -> new ItemStack(Items.EMERALD);
            case 3 -> new ItemStack(Items.CAKE);
            case 4 -> new ItemStack(Items.RABBIT_FOOT);
            default -> new ItemStack(Items.GOLDEN_CARROT, 4);
        };
    }

    private static ItemStack slimeStack(String path, int count) {
        ItemStack stack = LogicalItemStackBridge.toItemStack(
                LogicalItemStack.ofSlimefun(SlimefunItemId.parse("slimefun:" + path), count));
        return stack.isEmpty() ? ItemStack.EMPTY : stack;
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