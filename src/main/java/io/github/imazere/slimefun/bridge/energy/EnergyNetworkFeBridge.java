package io.github.imazere.slimefun.bridge.energy;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.neoforged.neoforge.transfer.energy.EnergyHandler;

import io.github.imazere.slimefun.api.energy.EnergyNetwork;
import io.github.imazere.slimefun.api.energy.EnergyNode;

/**
 * Wires {@link EnergyNetwork} nodes to NeoForge {@link EnergyHandler} (FE) stubs.
 *
 * <p>Does not register block capabilities yet — that lands with machine BlockEntities. This bridge
 * exposes handlers for nodes already present in the network.
 */
public final class EnergyNetworkFeBridge {
    private final EnergyNetwork network;
    private final EnergyConversion conversion;
    private final Map<UUID, EnergyNodeHandler> handlers = new ConcurrentHashMap<>();

    public EnergyNetworkFeBridge(EnergyNetwork network, EnergyConversion conversion) {
        this.network = Objects.requireNonNull(network, "network");
        this.conversion = Objects.requireNonNull(conversion, "conversion");
    }

    public EnergyNetworkFeBridge(EnergyNetwork network) {
        this(network, EnergyConversion.defaults());
    }

    public EnergyNetwork network() {
        return network;
    }

    public EnergyConversion conversion() {
        return conversion;
    }

    /**
     * Adds {@code node} to the network and returns its FE handler.
     */
    public EnergyNodeHandler addAndWrap(EnergyNode node) {
        network.addNode(Objects.requireNonNull(node, "node"));
        return wrapExisting(node.id());
    }

    /**
     * Returns (and caches) an {@link EnergyHandler} for a node already in the network.
     */
    public EnergyNodeHandler wrapExisting(UUID nodeId) {
        Objects.requireNonNull(nodeId, "nodeId");
        return handlers.computeIfAbsent(nodeId, id -> {
            EnergyNode node = network
                    .getNode(id)
                    .orElseThrow(() -> new IllegalArgumentException("Unknown energy node: " + id));
            return new EnergyNodeHandler(node, conversion);
        });
    }

    public Optional<EnergyHandler> getHandler(UUID nodeId) {
        Objects.requireNonNull(nodeId, "nodeId");
        EnergyNodeHandler cached = handlers.get(nodeId);
        if (cached != null) {
            return Optional.of(cached);
        }
        if (network.getNode(nodeId).isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(wrapExisting(nodeId));
    }

    public void invalidate(UUID nodeId) {
        handlers.remove(Objects.requireNonNull(nodeId, "nodeId"));
    }

    public int cachedHandlerCount() {
        return handlers.size();
    }
}
