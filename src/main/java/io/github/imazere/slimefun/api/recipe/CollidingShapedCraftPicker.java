package io.github.imazere.slimefun.api.recipe;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import io.github.imazere.slimefun.api.machine.MachineLocation;

import net.minecraft.core.BlockPos;

/**
 * When multiple shaped recipes share the same grid, alternates by station position so each recipe
 * can win an honest craft without held-item or output-slot hints.
 */
public final class CollidingShapedCraftPicker {
    private static final ConcurrentHashMap<Long, AtomicInteger> ROTATION = new ConcurrentHashMap<>();

    private CollidingShapedCraftPicker() {}

    public static Optional<SlimefunRecipe> pick(long stationKey, List<SlimefunRecipe> matches) {
        Objects.requireNonNull(matches, "matches");
        if (matches.isEmpty()) {
            return Optional.empty();
        }
        if (matches.size() == 1) {
            return Optional.of(matches.get(0));
        }
        int index = ROTATION.computeIfAbsent(stationKey, ignored -> new AtomicInteger(0)).getAndIncrement();
        return Optional.of(matches.get(Math.floorMod(index, matches.size())));
    }

    public static long keyFrom(MachineLocation location) {
        return Objects.requireNonNull(location, "location").key().hashCode();
    }

    public static long keyFrom(BlockPos pos) {
        return Objects.requireNonNull(pos, "pos").asLong();
    }

    public static long keyFrom(MatchedMultiblockOrigin origin) {
        return BlockPos.asLong(origin.x(), origin.y(), origin.z());
    }

    public record MatchedMultiblockOrigin(int x, int y, int z) {}
}