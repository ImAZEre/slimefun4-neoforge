package io.github.imazere.slimefun.bridge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import io.github.imazere.slimefun.api.catalog.gameplay.WorldActionHooks;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.machine.MachineLocation;
import io.github.imazere.slimefun.bridge.inventory.LogicalItemStackBridge;

/**
 * NeoForge world actors for industrial miners and block placers (installed from mod init).
 */
public final class WorldMachineActionHooks {
    private WorldMachineActionHooks() {}

    public static void install() {
        WorldActionHooks.installBlockPlacer(WorldMachineActionHooks::placeBlock);
    }

    public static boolean placeBlock(MachineLocation origin, LogicalItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        ServerLevel level = resolveLevel(origin);
        if (level == null) {
            return false;
        }
        ItemStack item = LogicalItemStackBridge.toItemStack(stack.withCount(1));
        if (item.isEmpty()) {
            return false;
        }
        Item raw = item.getItem();
        if (!(raw instanceof BlockItem blockItem)) {
            return false;
        }
        int x = origin.x().orElse(0);
        int y = origin.y().orElse(64);
        int z = origin.z().orElse(0);
        BlockPos base = new BlockPos(x, y, z);
        for (Direction dir : new Direction[] {
            Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.UP, Direction.DOWN
        }) {
            BlockPos target = base.relative(dir);
            if (!level.getBlockState(target).canBeReplaced()) {
                continue;
            }
            BlockState state = blockItem.getBlock().defaultBlockState();
            if (!state.canSurvive(level, target)) {
                continue;
            }
            return level.setBlock(target, state, Block.UPDATE_ALL);
        }
        return false;
    }

    private static ServerLevel resolveLevel(MachineLocation origin) {
        var server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            return null;
        }
        String dim = origin.dimension().orElse("minecraft:overworld");
        for (ServerLevel level : server.getAllLevels()) {
            Identifier key = level.dimension().identifier();
            if (key.toString().equals(dim)) {
                return level;
            }
        }
        return server.overworld();
    }
}
