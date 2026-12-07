package io.github.imazere.slimefun.api.energy;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;

/**
 * Undirected energy network graph: nodes, adjacency, BFS reachability, and transfer.
 *
 * <p>{@link #transfer(UUID, UUID, long)} succeeds when both nodes exist and a path of cable links
 * connects them (multi-hop), matching upstream energy network pathfinding.
 */
public final class EnergyNetwork {
    private final Map<UUID, EnergyNode> nodes = new HashMap<>();
    private final Map<UUID, Set<UUID>> adjacency = new HashMap<>();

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
        if (!from.equals(to) && findPath(from, to) == null) {
            return 0;
        }
        long extracted = source.extract(amount);
        long inserted = sink.insert(extracted);
        long leftover = extracted - inserted;
        if (leftover > 0) {
            source.insert(leftover);
        }
        return inserted;
    }

    /**
     * BFS from {@code start} to {@code goal}; returns the visited set size along the path for
     * tests, or {@code null} when unreachable.
     */
    private Set<UUID> findPath(UUID start, UUID goal) {
        Queue<UUID> queue = new ArrayDeque<>();
        Set<UUID> visited = new HashSet<>();
        queue.add(start);
        visited.add(start);
        while (!queue.isEmpty()) {
            UUID current = queue.poll();
            if (current.equals(goal)) {
                return visited;
            }
            Set<UUID> next = adjacency.get(current);
            if (next == null) {
                continue;
            }
            for (UUID neighbour : next) {
                if (visited.add(neighbour)) {
                    queue.add(neighbour);
                }
            }
        }
        return null;
    }

    private EnergyNode requireNode(UUID id) {
        EnergyNode node = nodes.get(id);
        if (node == null) {
            throw new IllegalArgumentException("Unknown energy node: " + id);
        }
        return node;
    }
}
