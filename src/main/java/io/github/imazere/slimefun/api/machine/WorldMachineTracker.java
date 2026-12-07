package io.github.imazere.slimefun.api.machine;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import io.github.imazere.slimefun.api.energy.EnergyNetwork;
import io.github.imazere.slimefun.api.energy.EnergyNode;
import io.github.imazere.slimefun.api.energy.EnergyNodeType;
import io.github.imazere.slimefun.api.fluid.FluidNetwork;
import io.github.imazere.slimefun.api.fluid.FluidStack;
import io.github.imazere.slimefun.api.fluid.FluidTank;
import io.github.imazere.slimefun.api.network.NetworkChannelType;
import io.github.imazere.slimefun.api.network.StorageNetwork;
import io.github.imazere.slimefun.api.network.StorageNetworkRegistry;
import io.github.imazere.slimefun.api.network.WirelessEndpoint;
import io.github.imazere.slimefun.api.network.WirelessNetwork;
import io.github.imazere.slimefun.api.tick.MachineTickScheduler;
import io.github.imazere.slimefun.api.tick.TickingMachine;
import io.github.imazere.slimefun.api.world.WorldEnvironmentView;

/**
 * Tracks placed machine instances and wires them into the energy network + tick scheduler.
 *
 * <p>Call {@link #place} when a machine block entity is created or loaded, and {@link #remove} when
 * it is broken or the chunk unloads in a way that should detach logical state.
 */
public final class WorldMachineTracker {
    private final EnergyNetwork energy;
    private final MachineTickScheduler ticker;
    private final FluidNetwork fluids;
    private final StorageNetworkRegistry storage;
    private final WirelessNetwork wireless;
    private final Map<MachineLocation, PlacedMachine> placed = new LinkedHashMap<>();

    public WorldMachineTracker(EnergyNetwork energy, MachineTickScheduler ticker) {
        this(energy, ticker, new FluidNetwork(), new StorageNetworkRegistry(), new WirelessNetwork());
    }

    public WorldMachineTracker(
            EnergyNetwork energy,
            MachineTickScheduler ticker,
            FluidNetwork fluids,
            StorageNetworkRegistry storage,
            WirelessNetwork wireless) {
        this.energy = Objects.requireNonNull(energy, "energy");
        this.ticker = Objects.requireNonNull(ticker, "ticker");
        this.fluids = Objects.requireNonNull(fluids, "fluids");
        this.storage = Objects.requireNonNull(storage, "storage");
        this.wireless = Objects.requireNonNull(wireless, "wireless");
    }

    /**
     * Spawns a placed machine from {@code definition} at {@code location}.
     *
     * @param existingEnergyId when non-null, reuses this UUID (chunk reload / persistence)
     * @param storedEnergy restored SF energy (clamped to capacity)
     */
    public synchronized PlacedMachine place(
            MachineDefinition definition,
            MachineLocation location,
            UUID existingEnergyId,
            long storedEnergy) {
        return place(definition, location, existingEnergyId, storedEnergy, null, PlacementExtras.EMPTY);
    }

    public synchronized PlacedMachine place(
            MachineDefinition definition,
            MachineLocation location,
            UUID existingEnergyId,
            long storedEnergy,
            WorldEnvironmentView environment) {
        return place(
                definition, location, existingEnergyId, storedEnergy, environment, PlacementExtras.EMPTY);
    }

    public synchronized PlacedMachine place(
            MachineDefinition definition,
            MachineLocation location,
            UUID existingEnergyId,
            long storedEnergy,
            WorldEnvironmentView environment,
            PlacementExtras extras) {
        Objects.requireNonNull(definition, "definition");
        Objects.requireNonNull(location, "location");
        Objects.requireNonNull(extras, "extras");
        if (placed.containsKey(location)) {
            throw new IllegalStateException("Machine already placed at " + location);
        }

        EnergyNode node = null;
        if (definition.hasEnergy()) {
            EnergyNodeType type = definition.energyType().orElseThrow();
            UUID id = existingEnergyId != null ? existingEnergyId : UUID.randomUUID();
            node = new EnergyNode(id, type, definition.energyCapacity());
            long clamped = Math.max(0, Math.min(storedEnergy, definition.energyCapacity()));
            if (clamped > 0) {
                node.setStored(clamped);
            }
            energy.addNode(node);
        } else if (existingEnergyId != null) {
            throw new IllegalArgumentException(
                    "Definition " + definition.id() + " has no energy but an energy id was provided");
        }

        FluidTank tank = null;
        if (definition.hasFluidTank()) {
            UUID tankId = extras.fluidTankId().orElseGet(UUID::randomUUID);
            tank = new FluidTank(
                    tankId, definition.fluidCapacityMb(), definition.acceptedFluidId().orElse(null));
            FluidStack restored = extras.fluidContent();
            if (!restored.isEmpty()) {
                long clamped = Math.min(restored.amountMb(), tank.capacityMb());
                tank.setContent(restored.withAmount(clamped));
            }
            fluids.addTank(tank);
        }

        StorageNetwork storageNetwork = null;
        if (definition.hasStorage()) {
            UUID storageId = extras.storageId().orElseGet(UUID::randomUUID);
            Optional<StorageNetwork> existing = storage.get(storageId);
            if (existing.isPresent()) {
                storageNetwork = existing.get();
            } else {
                storageNetwork = new StorageNetwork(storageId, definition.storageCapacity());
                storage.register(storageNetwork);
            }
        }

        WirelessEndpoint endpoint = null;
        if (definition.hasWireless()) {
            NetworkChannelType type = definition.wirelessType().orElseThrow();
            WirelessEndpoint.Role role = definition.wirelessRole().orElseThrow();
            UUID endpointId = extras.wirelessId().orElseGet(UUID::randomUUID);
            endpoint = new WirelessEndpoint(endpointId, location, type, role, null);
            wireless.addEndpoint(endpoint);
            extras.wirelessChannelId().ifPresent(channelId -> {
                if (wireless.getChannel(channelId).isPresent()) {
                    wireless.bind(endpointId, channelId);
                }
            });
        }

        PlacedMachineContext context = new PlacedMachineContext(
                definition.id(), location, node, environment, tank, storageNetwork, endpoint);
        TickingMachine logic = null;
        if (definition.hasLogic()) {
            logic = definition.logicFactory().orElseThrow().create(context);
            Objects.requireNonNull(logic, "logicFactory returned null for " + definition.id());
            ticker.register(logic);
        }

        PlacedMachine machine = new PlacedMachine(
                definition.id(), location, node, logic, environment, tank, storageNetwork, endpoint);
        placed.put(location, machine);
        if (node != null) {
            linkAdjacentEnergy(machine);
        }
        return machine;
    }

    /**
     * Connects {@code machine}'s energy node to any already-placed cardinal neighbour that also has
     * an energy node (cable / capacitor / generator / consumer adjacency).
     */
    private void linkAdjacentEnergy(PlacedMachine machine) {
        Optional<UUID> selfId = machine.energyId();
        if (selfId.isEmpty()) {
            return;
        }
        for (MachineLocation neighborLoc : machine.location().cardinalNeighbors()) {
            PlacedMachine neighbor = placed.get(neighborLoc);
            if (neighbor == null) {
                continue;
            }
            Optional<UUID> otherId = neighbor.energyId();
            if (otherId.isEmpty()) {
                continue;
            }
            if (!energy.areConnected(selfId.get(), otherId.get())) {
                energy.connect(selfId.get(), otherId.get());
            }
        }
    }

    public synchronized PlacedMachine place(MachineDefinition definition, MachineLocation location) {
        return place(definition, location, null, 0L);
    }

    public synchronized PlacedMachine place(
            MachineDefinition definition, MachineLocation location, WorldEnvironmentView environment) {
        return place(definition, location, null, 0L, environment, PlacementExtras.EMPTY);
    }

    public synchronized Optional<PlacedMachine> get(MachineLocation location) {
        return Optional.ofNullable(placed.get(Objects.requireNonNull(location, "location")));
    }

    public synchronized boolean remove(MachineLocation location) {
        Objects.requireNonNull(location, "location");
        PlacedMachine machine = placed.remove(location);
        if (machine == null) {
            return false;
        }
        machine.logic().ifPresent(ticker::unregister);
        machine.energyId().ifPresent(energy::removeNode);
        machine.fluidTankId().ifPresent(fluids::removeTank);
        machine.storageId().ifPresent(storage::remove);
        machine.wirelessId().ifPresent(wireless::removeEndpoint);
        return true;
    }

    public synchronized Collection<PlacedMachine> all() {
        return Collections.unmodifiableCollection(placed.values());
    }

    public synchronized int size() {
        return placed.size();
    }

    public synchronized void clear() {
        for (PlacedMachine machine : placed.values()) {
            machine.logic().ifPresent(ticker::unregister);
            machine.energyId().ifPresent(energy::removeNode);
            machine.fluidTankId().ifPresent(fluids::removeTank);
            machine.storageId().ifPresent(storage::remove);
            machine.wirelessId().ifPresent(wireless::removeEndpoint);
        }
        placed.clear();
    }

    public FluidNetwork fluids() {
        return fluids;
    }

    public StorageNetworkRegistry storage() {
        return storage;
    }

    public WirelessNetwork wireless() {
        return wireless;
    }
}
