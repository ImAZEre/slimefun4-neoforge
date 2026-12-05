package io.github.imazere.slimefun.bridge.fluid;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;

import io.github.imazere.slimefun.api.fluid.FluidNetwork;
import io.github.imazere.slimefun.api.fluid.FluidTank;

/**
 * Wires {@link FluidNetwork} tanks to NeoForge {@link ResourceHandler}{@link FluidResource} caps.
 */
public final class FluidNetworkCapBridge {
    private final FluidNetwork network;
    private final Map<UUID, FluidTankHandler> handlers = new ConcurrentHashMap<>();

    public FluidNetworkCapBridge(FluidNetwork network) {
        this.network = Objects.requireNonNull(network, "network");
    }

    public FluidNetwork network() {
        return network;
    }

    public FluidTankHandler addAndWrap(FluidTank tank) {
        network.addTank(Objects.requireNonNull(tank, "tank"));
        return wrapExisting(tank.id());
    }

    public FluidTankHandler wrapExisting(UUID tankId) {
        Objects.requireNonNull(tankId, "tankId");
        return handlers.computeIfAbsent(tankId, id -> {
            FluidTank tank = network
                    .getTank(id)
                    .orElseThrow(() -> new IllegalArgumentException("Unknown fluid tank: " + id));
            return new FluidTankHandler(tank);
        });
    }

    public Optional<ResourceHandler<FluidResource>> getHandler(UUID tankId) {
        Objects.requireNonNull(tankId, "tankId");
        FluidTankHandler cached = handlers.get(tankId);
        if (cached != null) {
            return Optional.of(cached);
        }
        if (network.getTank(tankId).isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(wrapExisting(tankId));
    }

    public void invalidate(UUID tankId) {
        handlers.remove(Objects.requireNonNull(tankId, "tankId"));
    }

    public int cachedHandlerCount() {
        return handlers.size();
    }
}
