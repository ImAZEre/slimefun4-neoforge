package io.github.imazere.slimefun.api.world;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Mutable in-memory {@link WorldEnvironmentView} for unit tests and offline machine logic.
 */
public final class StaticWorldEnvironmentView implements WorldEnvironmentView {
    private final String dimension;
    private boolean raining;
    private boolean thundering;
    private Long dayTime;
    private final Map<Long, Cell> cells = new HashMap<>();
    private final Map<Long, Integer> heights = new HashMap<>();
    private final Map<Long, String> blockIds = new HashMap<>();

    public StaticWorldEnvironmentView(String dimension) {
        this.dimension = requireDimension(dimension);
    }

    private static String requireDimension(String dimension) {
        Objects.requireNonNull(dimension, "dimension");
        if (dimension.isBlank()) {
            throw new IllegalArgumentException("dimension must not be blank");
        }
        return dimension;
    }

    public StaticWorldEnvironmentView raining(boolean raining) {
        this.raining = raining;
        return this;
    }

    public StaticWorldEnvironmentView thundering(boolean thundering) {
        this.thundering = thundering;
        return this;
    }

    public StaticWorldEnvironmentView dayTime(long ticks) {
        this.dayTime = Math.floorMod(ticks, 24_000L);
        return this;
    }

    public StaticWorldEnvironmentView setCell(int x, int y, int z, Cell cell) {
        cells.put(pack(x, y, z), Objects.requireNonNull(cell, "cell"));
        return this;
    }

    public StaticWorldEnvironmentView setHeight(int x, int z, int height) {
        heights.put(packColumn(x, z), height);
        return this;
    }

    public StaticWorldEnvironmentView setBlockId(int x, int y, int z, String blockId) {
        setBlockIdAt(x, y, z, blockId);
        return this;
    }

    @Override
    public String dimension() {
        return dimension;
    }

    @Override
    public boolean isWaterlogged(int x, int y, int z) {
        return cell(x, y, z).waterlogged();
    }

    @Override
    public boolean hasFluid(int x, int y, int z, FluidKind kind) {
        Objects.requireNonNull(kind, "kind");
        Cell c = cell(x, y, z);
        return switch (kind) {
            case WATER -> c.fluid() == FluidKind.WATER || c.waterlogged();
            case LAVA -> c.fluid() == FluidKind.LAVA;
            case ANY ->
                    c.fluid() == FluidKind.WATER
                            || c.fluid() == FluidKind.LAVA
                            || c.waterlogged();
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
        return Optional.ofNullable(heights.get(packColumn(x, z)));
    }

    @Override
    public boolean isRaining() {
        return raining;
    }

    @Override
    public boolean isThundering() {
        return thundering;
    }

    @Override
    public boolean canSeeSky(int x, int y, int z) {
        return cell(x, y, z).seeSky();
    }

    @Override
    public Optional<Integer> lightLevel(int x, int y, int z) {
        return Optional.ofNullable(cell(x, y, z).light());
    }

    @Override
    public Optional<String> biomeId(int x, int y, int z) {
        return Optional.ofNullable(cell(x, y, z).biomeId());
    }

    @Override
    public Optional<Long> dayTime() {
        return Optional.ofNullable(dayTime);
    }

    @Override
    public Optional<String> blockIdAt(int x, int y, int z) {
        return Optional.ofNullable(blockIds.get(pack(x, y, z)));
    }

    @Override
    public boolean setBlockIdAt(int x, int y, int z, String blockId) {
        if (blockId == null || blockId.isBlank()) {
            blockIds.remove(pack(x, y, z));
            return true;
        }
        blockIds.put(pack(x, y, z), blockId);
        return true;
    }

    @Override
    public boolean setWeather(boolean raining, boolean thundering) {
        this.raining = raining;
        this.thundering = thundering;
        return true;
    }

    private Cell cell(int x, int y, int z) {
        return cells.getOrDefault(pack(x, y, z), Cell.EMPTY);
    }

    private static long pack(int x, int y, int z) {
        return (((long) x & 0x1FFFFF) << 42) | (((long) y & 0xFFFFF) << 21) | ((long) z & 0x1FFFFF);
    }

    private static long packColumn(int x, int z) {
        return (((long) x) << 32) ^ (z & 0xFFFFFFFFL);
    }

    /**
     * Per-block environment cell for the static view.
     */
    public record Cell(
            FluidKind fluid, boolean waterlogged, boolean seeSky, Integer light, String biomeId) {
        public static final Cell EMPTY = new Cell(null, false, false, null, null);

        public Cell {
            if (light != null && (light < 0 || light > 15)) {
                throw new IllegalArgumentException("light must be 0..15");
            }
        }

        public static Cell water() {
            return new Cell(FluidKind.WATER, false, false, null, null);
        }

        public static Cell lava() {
            return new Cell(FluidKind.LAVA, false, false, null, null);
        }

        public static Cell ofWaterlogged() {
            return new Cell(null, true, false, null, null);
        }

        public Cell withSeeSky(boolean value) {
            return new Cell(fluid, waterlogged, value, light, biomeId);
        }

        public Cell withLight(int value) {
            return new Cell(fluid, waterlogged, seeSky, value, biomeId);
        }

        public Cell withBiome(String biome) {
            return new Cell(fluid, waterlogged, seeSky, light, biome);
        }
    }
}
