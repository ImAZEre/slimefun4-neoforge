package io.github.imazere.slimefun.api.energy;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Undirected energy network graph stub: nodes plus adjacency, plus a simple transfer API.
 *
 * <p>Pathfinding / loss / FE bridging are deferred. {@link #transfer(UUID, UUID, long)} only
 * succeeds when both nodes are present and directly connected (or are the same node).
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

    public synchronized boolean areConnected(UUID a, UUID b) {
        Objects.requireNonNull(a, "a");
        Objects.requireNonNull(b, "b");
        if (a.equals(b)) {
            return nodes.containsKey(a);
        }
        Set<UUID> neighbours = adjacency.get(a);
        return neighbours != null && neighbours.contains(b);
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
     * Transfers energy from {@code from} to {@code to} if they are the same node or directly linked.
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
        if (!from.equals(to) && !areConnected(from, to)) {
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

    private EnergyNode requireNode(UUID id) {
        EnergyNode node = nodes.get(id);
        if (node == null) {
            throw new IllegalArgumentException("Unknown energy node: " + id);
        }
        return node;
    }
}
