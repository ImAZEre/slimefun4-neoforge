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
import io.github.imazere.slimefun.api.tick.MachineTickScheduler;
import io.github.imazere.slimefun.api.tick.TickingMachine;

/**
 * Tracks placed machine instances and wires them into the energy network + tick scheduler.
 *
 * <p>Call {@link #place} when a machine block entity is created or loaded, and {@link #remove} when
 * it is broken or the chunk unloads in a way that should detach logical state.
 */
public final class WorldMachineTracker {
    private final EnergyNetwork energy;
    private final MachineTickScheduler ticker;
    private final Map<MachineLocation, PlacedMachine> placed = new LinkedHashMap<>();

    public WorldMachineTracker(EnergyNetwork energy, MachineTickScheduler ticker) {
        this.energy = Objects.requireNonNull(energy, "energy");
        this.ticker = Objects.requireNonNull(ticker, "ticker");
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
        Objects.requireNonNull(definition, "definition");
        Objects.requireNonNull(location, "location");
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

        PlacedMachineContext context = new PlacedMachineContext(definition.id(), location, node);
        TickingMachine logic = null;
        if (definition.hasLogic()) {
            logic = definition.logicFactory().orElseThrow().create(context);
            Objects.requireNonNull(logic, "logicFactory returned null for " + definition.id());
            ticker.register(logic);
        }

        PlacedMachine machine = new PlacedMachine(definition.id(), location, node, logic);
        placed.put(location, machine);
        return machine;
    }

    public synchronized PlacedMachine place(MachineDefinition definition, MachineLocation location) {
        return place(definition, location, null, 0L);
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
        }
        placed.clear();
    }
}
