package io.github.imazere.slimefun.api.energy;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;

/**
 * Undirected energy network graph: nodes, adjacency, BFS reachability, transfer, and distribute.
 *
 * <p>{@link #transfer(UUID, UUID, long)} succeeds when both nodes exist and a path of cable links
 * connects them (multi-hop), matching upstream energy network pathfinding. Multi-hop transfers
 * apply {@link #LOSS_PER_HOP} joules of loss per cable hop (floor; at least 0 delivered if loss
 * exceeds amount).
 *
 * <p>{@link #distribute(long)} pushes stored energy from generators/capacitors into reachable
 * hungry consumers (regulator tick).
 */
public final class EnergyNetwork {
    /** Joules lost per intermediate cable hop on a multi-hop transfer. */
    public static final long LOSS_PER_HOP = 1L;

    private final Map<UUID, EnergyNode> nodes = new HashMap<>();
    private final Map<UUID, Set<UUID>> adjacency = new HashMap<>();
    private int distributeCursor;

    public synchronized EnergyNode addNode(EnergyNode node) {
        Objects.requireNonNull(node, "node");
        if (nodes.containsKey(node.id())) {
            throw new IllegalStateException("Node already in network: " + node.id());
        }
        nodes.put(node.id(), node);
        adjacency.put(node.id(), new HashSet<>());
        return node;
    }

    public synchronized boolean removeNode(UUID id) {
        Objects.requireNonNull(id, "id");
        EnergyNode removed = nodes.remove(id);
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
            }
        }
        return true;
    }

    public synchronized Optional<EnergyNode> getNode(UUID id) {
        return Optional.ofNullable(nodes.get(Objects.requireNonNull(id, "id")));
    }

    public synchronized void connect(UUID a, UUID b) {
        Objects.requireNonNull(a, "a");
        Objects.requireNonNull(b, "b");
        if (a.equals(b)) {
            return;
        }
        requireNode(a);
        requireNode(b);
        adjacency.get(a).add(b);
        adjacency.get(b).add(a);
    }

    /** True when {@code a} and {@code b} share a direct cable edge (or are the same node). */
    public synchronized boolean areConnected(UUID a, UUID b) {
        Objects.requireNonNull(a, "a");
        Objects.requireNonNull(b, "b");
        if (a.equals(b)) {
            return nodes.containsKey(a);
        }
        Set<UUID> neighbours = adjacency.get(a);
        return neighbours != null && neighbours.contains(b);
    }

    /** True when a multi-hop path exists between {@code a} and {@code b}. */
    public synchronized boolean hasPath(UUID a, UUID b) {
        Objects.requireNonNull(a, "a");
        Objects.requireNonNull(b, "b");
        if (!nodes.containsKey(a) || !nodes.containsKey(b)) {
            return false;
        }
        if (a.equals(b)) {
            return true;
        }
        return findPath(a, b) != null;
    }

    public synchronized Set<UUID> neighbours(UUID id) {
        Set<UUID> neighbours = adjacency.get(Objects.requireNonNull(id, "id"));
        if (neighbours == null) {
            return Set.of();
        }
        return Collections.unmodifiableSet(neighbours);
    }

    public synchronized int nodeCount() {
        return nodes.size();
    }

    /** Snapshot of all nodes currently in the network. */
    public synchronized List<EnergyNode> nodes() {
        return List.copyOf(nodes.values());
    }

    /**
     * Pushes energy from generators and capacitors into reachable consumers that still have free
     * capacity. Each source may contribute up to {@code maxPerSource} joules this call. Consumers
     * are visited in round-robin order so no single sink starves the rest.
     *
     * @return total joules delivered into consumers (after hop loss)
     */
    public synchronized long distribute(long maxPerSource) {
        if (maxPerSource < 0) {
            throw new IllegalArgumentException("maxPerSource must be >= 0");
        }
        if (maxPerSource == 0 || nodes.isEmpty()) {
            return 0L;
        }
        List<EnergyNode> sources = new ArrayList<>();
        List<EnergyNode> sinks = new ArrayList<>();
        for (EnergyNode node : nodes.values()) {
            if ((node.type() == EnergyNodeType.GENERATOR || node.type() == EnergyNodeType.CAPACITOR)
                    && node.stored() > 0) {
                sources.add(node);
            }
            if (node.type() == EnergyNodeType.CONSUMER && node.freeCapacity() > 0) {
                sinks.add(node);
            }
        }
        if (sources.isEmpty() || sinks.isEmpty()) {
            return 0L;
        }
        long delivered = 0L;
        int sinkCount = sinks.size();
        for (EnergyNode source : sources) {
            long budget = Math.min(maxPerSource, source.stored());
            if (budget <= 0) {
                continue;
            }
            for (int attempt = 0; attempt < sinkCount && budget > 0; attempt++) {
                int index = Math.floorMod(distributeCursor + attempt, sinkCount);
                EnergyNode sink = sinks.get(index);
                if (sink.freeCapacity() <= 0) {
                    continue;
                }
                if (!hasPath(source.id(), sink.id())) {
                    continue;
                }
                long want = Math.min(budget, sink.freeCapacity());
                if (want <= 0) {
                    continue;
                }
                long before = source.stored();
                long moved = transfer(source.id(), sink.id(), want);
                if (moved <= 0) {
                    continue;
                }
                delivered += moved;
                budget -= before - source.stored();
                distributeCursor = Math.floorMod(index + 1, sinkCount);
            }
        }
        return delivered;
    }

    /**
     * Transfers energy from {@code from} to {@code to} when a cable path exists (BFS).
     *
     * @return amount actually transferred
     */
    public synchronized long transfer(UUID from, UUID to, long amount) {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        if (amount < 0) {
            throw new IllegalArgumentException("amount must be >= 0");
        }
        if (amount == 0) {
            return 0;
        }
        EnergyNode source = requireNode(from);
        EnergyNode sink = requireNode(to);
        if (from.equals(to)) {
            return 0;
        }
        int hops = pathHopCount(from, to);
        if (hops < 0) {
            return 0;
        }
        // Direct links (1 hop) are lossless; each intermediate hop burns LOSS_PER_HOP.
        long loss = Math.max(0, hops - 1) * LOSS_PER_HOP;
        long extracted = source.extract(amount);
        long afterLoss = Math.max(0L, extracted - loss);
        long inserted = sink.insert(afterLoss);
        long leftover = afterLoss - inserted;
        if (leftover > 0) {
            source.insert(leftover);
        }
        return inserted;
    }

    /**
     * BFS hop count between {@code start} and {@code goal} (number of edges). Returns {@code -1}
     * when unreachable.
     */
    private int pathHopCount(UUID start, UUID goal) {
        if (start.equals(goal)) {
            return 0;
        }
        Queue<UUID> queue = new ArrayDeque<>();
        Map<UUID, Integer> dist = new HashMap<>();
        queue.add(start);
        dist.put(start, 0);
        while (!queue.isEmpty()) {
            UUID current = queue.poll();
            int d = dist.get(current);
            Set<UUID> next = adjacency.get(current);
            if (next == null) {
                continue;
            }
            for (UUID neighbour : next) {
                if (dist.containsKey(neighbour)) {
                    continue;
                }
                int nd = d + 1;
                if (neighbour.equals(goal)) {
                    return nd;
                }
                dist.put(neighbour, nd);
                queue.add(neighbour);
            }
        }
        return -1;
    }

    /** True when a path exists (used by {@link #hasPath}). */
    private Set<UUID> findPath(UUID start, UUID goal) {
        if (pathHopCount(start, goal) < 0) {
            return null;
        }
        Set<UUID> visited = new HashSet<>();
        visited.add(start);
        visited.add(goal);
        return visited;
    }

    private EnergyNode requireNode(UUID id) {
        EnergyNode node = nodes.get(id);
        if (node == null) {
            throw new IllegalArgumentException("Unknown energy node: " + id);
        }
        return node;
    }
}
