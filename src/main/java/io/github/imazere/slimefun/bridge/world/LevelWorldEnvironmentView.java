package io.github.imazere.slimefun.bridge.world;

import java.util.Objects;
import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.FluidState;

import io.github.imazere.slimefun.api.world.FluidKind;
import io.github.imazere.slimefun.api.world.WorldEnvironmentView;

/**
 * {@link WorldEnvironmentView} backed by a live Minecraft {@link Level}.
 */
public final class LevelWorldEnvironmentView implements WorldEnvironmentView {
    private final Level level;

    public LevelWorldEnvironmentView(Level level) {
        this.level = Objects.requireNonNull(level, "level");
    }

    public Level level() {
        return level;
    }

    @Override
    public String dimension() {
        return level.dimension().identifier().toString();
    }

    @Override
    public boolean isWaterlogged(int x, int y, int z) {
        BlockPos pos = new BlockPos(x, y, z);
        if (!level.isLoaded(pos)) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        return state.hasProperty(BlockStateProperties.WATERLOGGED)
                && state.getValue(BlockStateProperties.WATERLOGGED);
    }

    @Override
    public boolean hasFluid(int x, int y, int z, FluidKind kind) {
        Objects.requireNonNull(kind, "kind");
        BlockPos pos = new BlockPos(x, y, z);
        if (!level.isLoaded(pos)) {
            return false;
        }
        FluidState fluid = level.getFluidState(pos);
        boolean water = !fluid.isEmpty() && fluid.is(FluidTags.WATER);
        boolean lava = !fluid.isEmpty() && fluid.is(FluidTags.LAVA);
        return switch (kind) {
            case WATER -> water || isWaterlogged(x, y, z);
            case LAVA -> lava;
            case ANY -> water || lava || isWaterlogged(x, y, z);
        };
    }

    @Override
    public int countAdjacentFluid(int x, int y, int z, FluidKind kind) {
        Objects.requireNonNull(kind, "kind");
        int count = 0;
        if (hasFluid(x + 1, y, z, kind)) {
            count++;
        }
        if (hasFluid(x - 1, y, z, kind)) {
            count++;
        }
        if (hasFluid(x, y + 1, z, kind)) {
            count++;
        }
        if (hasFluid(x, y - 1, z, kind)) {
            count++;
        }
        if (hasFluid(x, y, z + 1, kind)) {
            count++;
        }
        if (hasFluid(x, y, z - 1, kind)) {
            count++;
        }
        return count;
    }

    @Override
    public Optional<Integer> height(int x, int z) {
        BlockPos column = new BlockPos(x, level.getMinY(), z);
        if (!level.isLoaded(column)) {
            return Optional.empty();
        }
        return Optional.of(level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, x, z));
    }

    @Override
    public boolean isRaining() {
        return level.isRaining();
    }

    @Override
    public boolean isThundering() {
        return level.isThundering();
    }

    @Override
    public boolean canSeeSky(int x, int y, int z) {
        BlockPos pos = new BlockPos(x, y, z);
        if (!level.isLoaded(pos)) {
            return false;
        }
        return level.canSeeSky(pos);
    }

    @Override
    public Optional<Integer> lightLevel(int x, int y, int z) {
        BlockPos pos = new BlockPos(x, y, z);
        if (!level.isLoaded(pos)) {
            return Optional.empty();
        }
        return Optional.of(level.getMaxLocalRawBrightness(pos));
    }

    @Override
    public Optional<String> biomeId(int x, int y, int z) {
        BlockPos pos = new BlockPos(x, y, z);
        if (!level.isLoaded(pos)) {
            return Optional.empty();
        }
        return Optional.of(level.getBiome(pos).unwrapKey()
                .map(key -> key.identifier().toString())
                .orElse("unknown"));
    }

    @Override
    public Optional<Long> dayTime() {
        return Optional.of(Math.floorMod(level.getOverworldClockTime(), 24_000L));
    }
}
