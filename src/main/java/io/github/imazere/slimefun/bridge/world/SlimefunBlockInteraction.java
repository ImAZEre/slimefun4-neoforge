package io.github.imazere.slimefun.bridge.world;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.phys.shapes.Shapes;

/**
 * Approximates Bukkit {@code Material.isInteractable()} for medical / food item handlers.
 */
public final class SlimefunBlockInteraction {
    private SlimefunBlockInteraction() {}

    public static boolean isInteractable(Level level, BlockPos pos, BlockState state) {
        if (state == null || state.isAir()) {
            return false;
        }
        if (!state.getInteractionShape(level, pos).isEmpty()
                && state.getInteractionShape(level, pos) != Shapes.empty()) {
            return true;
        }
        if (state.getMenuProvider(level, pos) != null) {
            return true;
        }
        if (state.is(BlockTags.DOORS)
                || state.is(BlockTags.TRAPDOORS)
                || state.is(BlockTags.FENCE_GATES)
                || state.is(BlockTags.BUTTONS)
                || state.is(BlockTags.STANDING_SIGNS)
                || state.is(BlockTags.WALL_SIGNS)
                || state.is(BlockTags.STAIRS)
                || state.is(BlockTags.SLABS)
                || state.is(BlockTags.FENCES)
                || state.is(BlockTags.WALLS)
                || state.is(BlockTags.CANDLES)
                || state.is(Blocks.LEVER)
                || state.is(BlockTags.BEDS)
                || state.is(BlockTags.ANVIL)
                || state.is(BlockTags.CAMPFIRES)
                || state.is(BlockTags.SHULKER_BOXES)
                || state.is(Blocks.CHEST)
                || state.is(Blocks.TRAPPED_CHEST)
                || state.is(Blocks.BARREL)
                || state.is(Blocks.DISPENSER)
                || state.is(Blocks.DROPPER)
                || state.is(Blocks.HOPPER)
                || state.is(Blocks.FURNACE)
                || state.is(Blocks.BLAST_FURNACE)
                || state.is(Blocks.SMOKER)
                || state.is(Blocks.BREWING_STAND)
                || state.is(Blocks.ENCHANTING_TABLE)
                || state.is(Blocks.CRAFTING_TABLE)
                || state.is(Blocks.GRINDSTONE)
                || state.is(Blocks.STONECUTTER)
                || state.is(Blocks.LOOM)
                || state.is(Blocks.CARTOGRAPHY_TABLE)
                || state.is(Blocks.SMITHING_TABLE)
                || state.is(Blocks.BELL)
                || state.is(Blocks.LECTERN)
                || state.is(Blocks.NOTE_BLOCK)
                || state.is(Blocks.JUKEBOX)
                || state.is(Blocks.BEACON)
                || state.is(Blocks.DAYLIGHT_DETECTOR)
                || state.is(Blocks.COMPOSTER)
                || state.is(Blocks.CAKE)
                || state.is(Blocks.CRAFTER)) {
            return true;
        }
        return level.getBlockEntity(pos) != null;
    }
}