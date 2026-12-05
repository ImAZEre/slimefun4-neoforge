package io.github.imazere.slimefun.bridge.multiblock;

import java.util.Objects;
import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import io.github.imazere.slimefun.api.multiblock.StructureWorldView;
import io.github.imazere.slimefun.bridge.machine.MachineBlock;

/**
 * {@link StructureWorldView} backed by a Minecraft {@link Level}.
 */
public final class LevelStructureWorldView implements StructureWorldView {
    private final Level level;

    public LevelStructureWorldView(Level level) {
        this.level = Objects.requireNonNull(level, "level");
    }

    @Override
    public Optional<String> blockIdAt(int x, int y, int z) {
        BlockPos pos = new BlockPos(x, y, z);
        if (!level.isLoaded(pos)) {
            return Optional.empty();
        }
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) {
            return Optional.empty();
        }
        if (state.getBlock() instanceof MachineBlock machineBlock) {
            return Optional.of(machineBlock.slimefunId().toString());
        }
        return Optional.of(state.getBlock().builtInRegistryHolder().key().identifier().toString());
    }
}
