package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Queue;
import java.util.Set;
import java.util.function.Predicate;

import net.minecraft.core.BlockPos;

/**
 * Flood-fill for {@code Pickaxe of Vein Mining}: same block type within {@code maxBlocks}.
 */
public final class VeinMiningLogic {
    private VeinMiningLogic() {}

    public static List<BlockPos> collectVein(
            BlockPos origin,
            Predicate<BlockPos> matches,
            int maxBlocks,
            int maxManhattanSpread) {
        Objects.requireNonNull(origin, "origin");
        Objects.requireNonNull(matches, "matches");
        if (maxBlocks < 1) {
            return List.of();
        }
        int spread = Math.max(1, maxManhattanSpread);
        List<BlockPos> vein = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        Queue<BlockPos> open = new ArrayDeque<>();
        open.add(origin);
        seen.add(origin);

        while (!open.isEmpty() && vein.size() < maxBlocks) {
            BlockPos at = open.poll();
            if (!matches.test(at)) {
                continue;
            }
            vein.add(at);
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0) {
                            continue;
                        }
                        BlockPos next = at.offset(dx, dy, dz);
                        if (seen.contains(next)) {
                            continue;
                        }
                        if (origin.distManhattan(next) > spread) {
                            continue;
                        }
                        seen.add(next);
                        open.add(next);
                    }
                }
            }
        }
        return vein;
    }
}