package io.github.imazere.slimefun.api.multiblock;

import java.util.Optional;

/**
 * Read-only world access for multiblock matching (testable without Minecraft).
 *
 * <p>Returned ids should be {@code namespace:path} for vanilla blocks, or a Slimefun item id
 * string when the block is a bound Slimefun machine/block.
 */
@FunctionalInterface
public interface StructureWorldView {
    Optional<String> blockIdAt(int x, int y, int z);
}
