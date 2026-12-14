package io.github.imazere.slimefun.api.world;

import java.util.Optional;

/**
 * Loader-agnostic snapshot/query surface for world environment checks used by generators and
 * machines (water/lava adjacency, height, weather, sky access).
 *
 * <p>Bridges supply a live view over a Minecraft {@code Level}; unit tests use in-memory stubs.
 */
public interface WorldEnvironmentView {
    /** Dimension / level id (e.g. {@code minecraft:overworld}). */
    String dimension();

    boolean isWaterlogged(int x, int y, int z);

    /**
     * True when the block at the position is (or contains) the requested fluid kind.
     *
     * <p>{@link FluidKind#ANY} matches water or lava (including waterlogged water).
     */
    boolean hasFluid(int x, int y, int z, FluidKind kind);

    /** Counts neighbouring blocks (6-adjacent) that match {@code kind}. */
    int countAdjacentFluid(int x, int y, int z, FluidKind kind);

    /** Highest non-air motion-blocking height at column {@code (x, z)}, if known. */
    Optional<Integer> height(int x, int z);

    boolean isRaining();

    boolean isThundering();

    boolean canSeeSky(int x, int y, int z);

    /** Sky / block light at the position when available (0–15). */
    Optional<Integer> lightLevel(int x, int y, int z);

    /** Biome registry id when available (e.g. {@code minecraft:plains}). */
    Optional<String> biomeId(int x, int y, int z);

    /**
     * World time of day in ticks mod 24_000 ({@code 0} = sunrise), when known. Empty when the view has
     * no clock (e.g. static test stubs without an explicit time).
     */
    Optional<Long> dayTime();

    /**
     * Registry id of the block at the position when the view tracks block identities (e.g.
     * {@code minecraft:stone}). Empty when unknown or air.
     */
    default Optional<String> blockIdAt(int x, int y, int z) {
        return Optional.empty();
    }

    /**
     * Writes a block registry id at the position. Returns {@code true} when the view accepted the
     * mutation.
     */
    default boolean setBlockIdAt(int x, int y, int z, String blockId) {
        return false;
    }

    /**
     * Sets raining / thundering. Returns {@code true} when the view is writable.
     */
    default boolean setWeather(boolean raining, boolean thundering) {
        return false;
    }
}
