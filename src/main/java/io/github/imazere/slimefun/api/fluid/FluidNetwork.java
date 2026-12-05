package io.github.imazere.slimefun.api.fluid;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Undirected fluid network graph: tanks plus adjacency, plus a direct-neighbour transfer API.
 *
 * <p>Pipe loss / pressure / NeoForge FluidHandler bridging are deferred; this unblocks addon tank
 * and pipe logics that need a shared graph contract.
 */
public final class FluidNetwork {
    private final Map<UUID, FluidTank> tanks = new HashMap<>();
    private final Map<UUID, Set<UUID>> adjacency = new HashMap<>();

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
            }
        }
        return true;
    }

    public synchronized Optional<FluidTank> getTank(UUID id) {
        return Optional.ofNullable(tanks.get(Objects.requireNonNull(id, "id")));
    }

    public synchronized void connect(UUID a, UUID b) {
        Objects.requireNonNull(a, "a");
        Objects.requireNonNull(b, "b");
        if (a.equals(b)) {
            return;
        }
        requireTank(a);
        requireTank(b);
        adjacency.get(a).add(b);
        adjacency.get(b).add(a);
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

    /**
     * Transfers fluid from {@code from} to {@code to} if they are the same tank or directly linked.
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

    private FluidTank requireTank(UUID id) {
        FluidTank tank = tanks.get(id);
        if (tank == null) {
            throw new IllegalArgumentException("Unknown fluid tank: " + id);
        }
        return tank;
    }
}
