package io.github.imazere.slimefun.api.fluid;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Undirected fluid network graph with adjacency, edge pipe properties, multi-hop routing, and
 * pressure-aware transfer with per-hop loss.
 *
 * <p>NeoForge Fluid.BLOCK caps are provided by {@code bridge.fluid.FluidTankHandler}. Direct
 * {@link #transfer} remains lossless and one-hop for backward compatibility; use
 * {@link #transferAlongPath} / {@link #transferWithPressure} for pipe modeling.
 */
public final class FluidNetwork {
    private final Map<UUID, FluidTank> tanks = new HashMap<>();
    private final Map<UUID, Set<UUID>> adjacency = new HashMap<>();
    private final Map<EdgeKey, FluidPipeProperties> edges = new HashMap<>();

    public synchronized FluidTank addTank(FluidTank tank) {
        Objects.requireNonNull(tank, "tank");
        if (tanks.containsKey(tank.id())) {
            throw new IllegalStateException("Tank already in network: " + tank.id());
        }
        tanks.put(tank.id(), tank);
        adjacency.put(tank.id(), new HashSet<>());
        return tank;
    }

    public synchronized boolean removeTank(UUID id) {
        Objects.requireNonNull(id, "id");
        FluidTank removed = tanks.remove(id);
        if (removed == null) {
            return false;
        }
        Set<UUID> neighbours = adjacency.remove(id);
        if (neighbours != null) {
            for (UUID neighbour : neighbours) {
                Set<UUID> other = adjacency.get(neighbour);
                if (other != null) {
                    other.remove(id);
                }
                edges.remove(EdgeKey.of(id, neighbour));
            }
        }
        return true;
    }

    public synchronized Optional<FluidTank> getTank(UUID id) {
        return Optional.ofNullable(tanks.get(Objects.requireNonNull(id, "id")));
    }

    /** Connects two tanks with {@link FluidPipeProperties#DEFAULT} (unlimited, lossless). */
    public synchronized void connect(UUID a, UUID b) {
        connect(a, b, FluidPipeProperties.DEFAULT);
    }

    public synchronized void connect(UUID a, UUID b, FluidPipeProperties properties) {
        Objects.requireNonNull(a, "a");
        Objects.requireNonNull(b, "b");
        Objects.requireNonNull(properties, "properties");
        if (a.equals(b)) {
            return;
        }
        requireTank(a);
        requireTank(b);
        adjacency.get(a).add(b);
        adjacency.get(b).add(a);
        edges.put(EdgeKey.of(a, b), properties);
    }

    public synchronized boolean disconnect(UUID a, UUID b) {
        Objects.requireNonNull(a, "a");
        Objects.requireNonNull(b, "b");
        if (a.equals(b)) {
            return false;
        }
        Set<UUID> fromA = adjacency.get(a);
        Set<UUID> fromB = adjacency.get(b);
        boolean removed = false;
        if (fromA != null) {
            removed |= fromA.remove(b);
        }
        if (fromB != null) {
            removed |= fromB.remove(a);
        }
        edges.remove(EdgeKey.of(a, b));
        return removed;
    }

    public synchronized Optional<FluidPipeProperties> edgeProperties(UUID a, UUID b) {
        Objects.requireNonNull(a, "a");
        Objects.requireNonNull(b, "b");
        if (a.equals(b)) {
            return Optional.empty();
        }
        return Optional.ofNullable(edges.get(EdgeKey.of(a, b)));
    }

    public synchronized boolean areConnected(UUID a, UUID b) {
        Objects.requireNonNull(a, "a");
        Objects.requireNonNull(b, "b");
        if (a.equals(b)) {
            return tanks.containsKey(a);
        }
        Set<UUID> neighbours = adjacency.get(a);
        return neighbours != null && neighbours.contains(b);
    }

    /** True when a path of any length exists (or {@code a.equals(b)} and the tank exists). */
    public synchronized boolean areReachable(UUID a, UUID b) {
        return findShortestPath(a, b).isPresent();
    }

    public synchronized Set<UUID> neighbours(UUID id) {
        Set<UUID> neighbours = adjacency.get(Objects.requireNonNull(id, "id"));
        if (neighbours == null) {
            return Set.of();
        }
        return Collections.unmodifiableSet(neighbours);
    }

    public synchronized int tankCount() {
        return tanks.size();
    }

    public synchronized int edgeCount() {
        return edges.size();
    }

    /**
     * BFS shortest path (fewest hops). Empty when either tank is missing or unreachable.
     */
    public synchronized Optional<FluidPath> findShortestPath(UUID from, UUID to) {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        if (!tanks.containsKey(from) || !tanks.containsKey(to)) {
            return Optional.empty();
        }
        if (from.equals(to)) {
            return Optional.of(new FluidPath(List.of(from), List.of()));
        }
        Map<UUID, UUID> prev = new HashMap<>();
        ArrayDeque<UUID> queue = new ArrayDeque<>();
        queue.add(from);
        prev.put(from, from);
        while (!queue.isEmpty()) {
            UUID current = queue.removeFirst();
            if (current.equals(to)) {
                break;
            }
            for (UUID next : adjacency.getOrDefault(current, Set.of())) {
                if (!prev.containsKey(next)) {
                    prev.put(next, current);
                    queue.addLast(next);
                }
            }
        }
        if (!prev.containsKey(to)) {
            return Optional.empty();
        }
        List<UUID> nodes = new ArrayList<>();
        for (UUID at = to; ; at = prev.get(at)) {
            nodes.add(at);
            if (at.equals(from)) {
                break;
            }
        }
        Collections.reverse(nodes);
        List<FluidPipeProperties> pathEdges = new ArrayList<>(nodes.size() - 1);
        for (int i = 0; i < nodes.size() - 1; i++) {
            pathEdges.add(edges.getOrDefault(
                    EdgeKey.of(nodes.get(i), nodes.get(i + 1)), FluidPipeProperties.DEFAULT));
        }
        return Optional.of(new FluidPath(nodes, pathEdges));
    }

    /**
     * Transfers fluid from {@code from} to {@code to} if they are the same tank or directly linked.
     * Lossless; one hop only. Prefer {@link #transferAlongPath} for pipe loss.
     *
     * @return milli-buckets actually transferred
     */
    public synchronized long transfer(UUID from, UUID to, long amountMb) {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        if (amountMb < 0) {
            throw new IllegalArgumentException("amountMb must be >= 0");
        }
        if (amountMb == 0) {
            return 0;
        }
        FluidTank source = requireTank(from);
        FluidTank sink = requireTank(to);
        if (!from.equals(to) && !areConnected(from, to)) {
            return 0;
        }
        FluidStack extracted = source.extract(amountMb);
        if (extracted.isEmpty()) {
            return 0;
        }
        long inserted = sink.insert(extracted);
        long leftover = extracted.amountMb() - inserted;
        if (leftover > 0) {
            source.insert(extracted.withAmount(leftover));
        }
        return inserted;
    }

    /**
     * Multi-hop transfer along the shortest path with per-edge resistance loss and throughput caps.
     * Does not apply pressure limiting (see {@link #transferWithPressure}).
     */
    public synchronized FluidTransferResult transferAlongPath(UUID from, UUID to, long amountMb) {
        return transferInternal(from, to, amountMb, false);
    }

    /**
     * Like {@link #transferAlongPath} but scales the attempted amount by positive ΔP
     * ({@code source.pressure() − sink.pressure()}). No flow when sink pressure ≥ source pressure.
     */
    public synchronized FluidTransferResult transferWithPressure(UUID from, UUID to, long amountMb) {
        return transferInternal(from, to, amountMb, true);
    }

    private FluidTransferResult transferInternal(
            UUID from, UUID to, long amountMb, boolean pressureLimited) {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        if (amountMb < 0) {
            throw new IllegalArgumentException("amountMb must be >= 0");
        }
        if (amountMb == 0) {
            return new FluidTransferResult(0, 0, 0, 0, 0);
        }
        Optional<FluidPath> pathOpt = findShortestPath(from, to);
        if (pathOpt.isEmpty()) {
            return new FluidTransferResult(amountMb, 0, 0, 0, 0);
        }
        FluidPath path = pathOpt.get();
        FluidTank source = requireTank(from);
        FluidTank sink = requireTank(to);
        if (from.equals(to)) {
            return new FluidTransferResult(amountMb, 0, 0, 0, 0);
        }

        long attempt = amountMb;
        if (pressureLimited) {
            double delta = source.pressure() - sink.pressure();
            if (delta <= 0.0) {
                return new FluidTransferResult(amountMb, 0, 0, 0, path.hops());
            }
            attempt = Math.max(0L, Math.round(amountMb * Math.min(1.0, delta)));
            if (attempt == 0) {
                return new FluidTransferResult(amountMb, 0, 0, 0, path.hops());
            }
        }

        long throughputCap = path.minThroughputMb();
        if (throughputCap == 0) {
            return new FluidTransferResult(amountMb, 0, 0, 0, path.hops());
        }
        attempt = Math.min(attempt, throughputCap);

        double survival = path.survivalFraction();
        // Extract enough that after loss the sink can receive up to free capacity.
        long sinkFree = sink.freeCapacityMb();
        if (sinkFree <= 0) {
            return new FluidTransferResult(amountMb, 0, 0, 0, path.hops());
        }
        long maxDeliverable = Math.min(attempt, sinkFree);
        long extractBudget =
                survival <= 0.0
                        ? maxDeliverable
                        : Math.min(attempt, (long) Math.ceil(maxDeliverable / survival));

        FluidStack extracted = source.extract(extractBudget);
        if (extracted.isEmpty()) {
            return new FluidTransferResult(amountMb, 0, 0, 0, path.hops());
        }
        long extractedMb = extracted.amountMb();
        long deliveredTarget = Math.min(sinkFree, Math.round(extractedMb * survival));
        long lostMb = Math.max(0L, extractedMb - deliveredTarget);
        if (deliveredTarget <= 0) {
            // Everything lost to resistance; do not insert.
            return new FluidTransferResult(amountMb, extractedMb, 0, extractedMb, path.hops());
        }
        FluidStack toInsert = extracted.withAmount(deliveredTarget);
        long inserted = sink.insert(toInsert);
        long undelivered = deliveredTarget - inserted;
        if (undelivered > 0) {
            // Sink rejected part (filter); refund undelivered + restore proportional loss fairness:
            // refund undelivered only (loss already gone).
            source.insert(extracted.withAmount(undelivered));
            long actualExtracted = extractedMb - undelivered;
            long actualLost = Math.max(0L, actualExtracted - inserted);
            return new FluidTransferResult(amountMb, actualExtracted, inserted, actualLost, path.hops());
        }
        return new FluidTransferResult(amountMb, extractedMb, inserted, lostMb, path.hops());
    }

    private FluidTank requireTank(UUID id) {
        FluidTank tank = tanks.get(id);
        if (tank == null) {
            throw new IllegalArgumentException("Unknown fluid tank: " + id);
        }
        return tank;
    }

    private record EdgeKey(UUID lo, UUID hi) {
        static EdgeKey of(UUID a, UUID b) {
            int cmp = a.compareTo(b);
            return cmp <= 0 ? new EdgeKey(a, b) : new EdgeKey(b, a);
        }
    }
}
