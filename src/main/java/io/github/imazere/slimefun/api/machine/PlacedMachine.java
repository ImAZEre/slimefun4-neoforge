package io.github.imazere.slimefun.api.machine;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import io.github.imazere.slimefun.api.energy.EnergyNode;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.tick.TickingMachine;

/**
 * Live world instance created from a {@link MachineDefinition}.
 */
public final class PlacedMachine {
    private final SlimefunItemId itemId;
    private final MachineLocation location;
    private final EnergyNode energy;
    private final TickingMachine logic;

    public PlacedMachine(
            SlimefunItemId itemId, MachineLocation location, EnergyNode energy, TickingMachine logic) {
        this.itemId = Objects.requireNonNull(itemId, "itemId");
        this.location = Objects.requireNonNull(location, "location");
        this.energy = energy;
        this.logic = logic;
        if (energy == null && logic == null) {
            throw new IllegalArgumentException("placed machine needs energy and/or logic");
        }
    }

    public SlimefunItemId itemId() {
        return itemId;
    }

    public MachineLocation location() {
        return location;
    }

    public Optional<EnergyNode> energy() {
        return Optional.ofNullable(energy);
    }

    public Optional<UUID> energyId() {
        return energy == null ? Optional.empty() : Optional.of(energy.id());
    }

    public Optional<TickingMachine> logic() {
        return Optional.ofNullable(logic);
    }
}
