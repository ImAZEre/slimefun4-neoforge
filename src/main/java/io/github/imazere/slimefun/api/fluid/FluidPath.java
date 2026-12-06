package io.github.imazere.slimefun.api.fluid;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Ordered tank ids from source to sink inclusive, plus the edges between them.
 */
public record FluidPath(List<UUID> tankIds, List<FluidPipeProperties> edges) {
    public FluidPath {
        Objects.requireNonNull(tankIds, "tankIds");
        Objects.requireNonNull(edges, "edges");
        tankIds = List.copyOf(tankIds);
        edges = List.copyOf(edges);
        if (tankIds.isEmpty()) {
            throw new IllegalArgumentException("tankIds must not be empty");
        }
        if (edges.size() != Math.max(0, tankIds.size() - 1)) {
            throw new IllegalArgumentException("edges size must be tankIds.size() - 1");
        }
    }

    public UUID source() {
        return tankIds.getFirst();
    }

    public UUID sink() {
        return tankIds.getLast();
    }

    public int hops() {
        return edges.size();
    }

    public long minThroughputMb() {
        long min = Long.MAX_VALUE;
        for (FluidPipeProperties edge : edges) {
            min = Math.min(min, edge.throughputMb());
        }
        return min == Long.MAX_VALUE ? Long.MAX_VALUE : min;
    }

    /** Survival fraction after all hop resistances: ∏(1 − r). */
    public double survivalFraction() {
        double survival = 1.0;
        for (FluidPipeProperties edge : edges) {
            survival *= (1.0 - edge.resistance());
        }
        return survival;
    }
}
