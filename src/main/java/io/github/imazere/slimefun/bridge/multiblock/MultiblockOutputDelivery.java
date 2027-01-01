package io.github.imazere.slimefun.bridge.multiblock;

import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import io.github.imazere.slimefun.api.catalog.gameplay.MenuProcessing;
import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.bridge.inventory.LogicalItemStackBridge;
import io.github.imazere.slimefun.bridge.machine.MachineBlockEntity;

/**
 * Delivers multiblock craft output into the support dispenser or an adjacent output chest, matching
 * upstream Enhanced Crafting Table behaviour.
 */
public final class MultiblockOutputDelivery {
    private MultiblockOutputDelivery() {}

    public static boolean canDeliver(
            Level level, BlockPos origin, BlockPos support, ItemStack primary, ItemStack secondary) {
        return simulateLeftover(level, origin, support, primary, secondary) == 0;
    }

    public static boolean deliver(
            Level level, BlockPos origin, BlockPos support, ItemStack primary, ItemStack secondary) {
        if (primary == null || primary.isEmpty()) {
            return false;
        }
        if (simulateLeftover(level, origin, support, primary, secondary) != 0) {
            return false;
        }
        int left = insertStacks(level, origin, support, primary.copy(), secondary);
        return left == 0;
    }

    private static int simulateLeftover(
            Level level, BlockPos origin, BlockPos support, ItemStack primary, ItemStack secondary) {
        int left = simulateInsertIntoSupport(level, support, primary);
        if (left > 0) {
            left = simulateInsertIntoOutputChest(level, origin, primary.copyWithCount(left));
        }
        if (left > 0) {
            return left;
        }
        if (secondary != null && !secondary.isEmpty()) {
            int bonusLeft = simulateInsertIntoSupport(level, support, secondary);
            if (bonusLeft > 0) {
                bonusLeft = simulateInsertIntoOutputChest(level, origin, secondary.copyWithCount(bonusLeft));
            }
            if (bonusLeft > 0) {
                return bonusLeft;
            }
        }
        return 0;
    }

    private static int insertStacks(
            Level level, BlockPos origin, BlockPos support, ItemStack primary, ItemStack secondary) {
        int left = tryInsertIntoSupport(level, support, primary);
        if (left > 0) {
            left = tryInsertIntoOutputChest(level, origin, primary.copyWithCount(left));
        }
        if (left > 0) {
            return left;
        }
        if (secondary != null && !secondary.isEmpty()) {
            int bonusLeft = tryInsertIntoSupport(level, support, secondary.copy());
            if (bonusLeft > 0) {
                bonusLeft = tryInsertIntoOutputChest(level, origin, secondary.copyWithCount(bonusLeft));
            }
            if (bonusLeft > 0) {
                return bonusLeft;
            }
        }
        return 0;
    }

    private static int simulateInsertIntoSupport(Level level, BlockPos support, ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return 0;
        }
        BlockEntity be = level.getBlockEntity(support);
        if (!(be instanceof Container container)) {
            return stack.getCount();
        }
        int remaining = stack.getCount();
        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            ItemStack existing = container.getItem(slot);
            if (existing == null || existing.isEmpty()) {
                remaining = 0;
                break;
            }
            if (!ItemStack.isSameItemSameComponents(existing, stack)) {
                continue;
            }
            int space = existing.getMaxStackSize() - existing.getCount();
            if (space <= 0) {
                continue;
            }
            remaining -= Math.min(space, remaining);
            if (remaining <= 0) {
                break;
            }
        }
        return remaining;
    }

    private static int simulateInsertIntoOutputChest(Level level, BlockPos origin, ItemStack stack) {
        if (stack.isEmpty()) {
            return 0;
        }
        LogicalItemStack logical = LogicalItemStackBridge.fromItemStack(stack);
        for (Direction direction : Direction.values()) {
            BlockPos at = origin.relative(direction);
            Optional<BlockMenu> menu = menuAt(level, at);
            if (menu.isEmpty()) {
                continue;
            }
            int leftover = MenuProcessing.insertOutput(menu.get(), logical);
            if (leftover < stack.getCount()) {
                return leftover;
            }
        }
        return stack.getCount();
    }

    private static int tryInsertIntoSupport(Level level, BlockPos support, ItemStack stack) {
        BlockEntity be = level.getBlockEntity(support);
        if (!(be instanceof Container container)) {
            return stack.getCount();
        }
        int remaining = stack.getCount();
        for (int slot = 0; slot < container.getContainerSize() && remaining > 0; slot++) {
            ItemStack existing = container.getItem(slot);
            if (existing == null || existing.isEmpty()) {
                container.setItem(slot, stack.copyWithCount(remaining));
                remaining = 0;
                break;
            }
            if (!ItemStack.isSameItemSameComponents(existing, stack)) {
                continue;
            }
            int space = existing.getMaxStackSize() - existing.getCount();
            if (space <= 0) {
                continue;
            }
            int move = Math.min(space, remaining);
            existing.grow(move);
            container.setItem(slot, existing);
            remaining -= move;
        }
        return remaining;
    }

    private static int tryInsertIntoOutputChest(Level level, BlockPos origin, ItemStack stack) {
        if (stack.isEmpty()) {
            return 0;
        }
        LogicalItemStack logical = LogicalItemStackBridge.fromItemStack(stack);
        for (Direction direction : Direction.values()) {
            BlockPos at = origin.relative(direction);
            Optional<BlockMenu> menu = menuAt(level, at);
            if (menu.isEmpty()) {
                continue;
            }
            int leftover = MenuProcessing.insertOutput(menu.get(), logical);
            if (leftover < stack.getCount()) {
                return leftover;
            }
        }
        return stack.getCount();
    }

    private static Optional<BlockMenu> menuAt(Level level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof MachineBlockEntity machine)) {
            return Optional.empty();
        }
        SlimefunItemId id = machine.slimefunId();
        if (id == null || !"output_chest".equals(id.path())) {
            return Optional.empty();
        }
        return machine.menu();
    }
}