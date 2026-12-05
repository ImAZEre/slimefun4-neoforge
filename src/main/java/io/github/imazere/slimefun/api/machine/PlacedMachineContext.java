package io.github.imazere.slimefun.api.machine;

import java.util.Objects;
import java.util.Optional;

import io.github.imazere.slimefun.api.energy.EnergyNode;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Context passed to {@link MachineDefinition.LogicFactory} when a machine is spawned in the world.
 */
public final class PlacedMachineContext {
    private final SlimefunItemId itemId;
    private final MachineLocation location;
    private final EnergyNode energy;

    public PlacedMachineContext(SlimefunItemId itemId, MachineLocation location, EnergyNode energy) {
        this.itemId = Objects.requireNonNull(itemId, "itemId");
        this.location = Objects.requireNonNull(location, "location");
        this.energy = energy;
    }

    public SlimefunItemId itemId() {
        return itemId;
    }

    public MachineLocation location() {
        return location;
    }

    /**
     * Energy node for this placed instance, if the definition requested one.
     */
    public Optional<EnergyNode> energy() {
        return Optional.ofNullable(energy);
    }

    /**
     * @throws IllegalStateException if this machine has no energy node
     */
    public EnergyNode requireEnergy() {
        if (energy == null) {
            throw new IllegalStateException("Machine " + itemId + " has no energy node");
        }
        return energy;
    }
}
