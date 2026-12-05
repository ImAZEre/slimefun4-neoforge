package io.github.imazere.slimefun.api.machine;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import io.github.imazere.slimefun.api.energy.EnergyNode;
import io.github.imazere.slimefun.api.fluid.FluidTank;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.network.StorageNetwork;
import io.github.imazere.slimefun.api.network.WirelessEndpoint;
import io.github.imazere.slimefun.api.tick.TickingMachine;
import io.github.imazere.slimefun.api.world.WorldEnvironmentView;

/**
 * Live world instance created from a {@link MachineDefinition}.
 */
public final class PlacedMachine {
    private final SlimefunItemId itemId;
    private final MachineLocation location;
    private final EnergyNode energy;
    private final TickingMachine logic;
    private final WorldEnvironmentView environment;
    private final FluidTank fluidTank;
    private final StorageNetwork storage;
    private final WirelessEndpoint wireless;

    public PlacedMachine(
            SlimefunItemId itemId, MachineLocation location, EnergyNode energy, TickingMachine logic) {
        this(itemId, location, energy, logic, null, null, null, null);
    }

    public PlacedMachine(
            SlimefunItemId itemId,
            MachineLocation location,
            EnergyNode energy,
            TickingMachine logic,
            WorldEnvironmentView environment,
            FluidTank fluidTank,
            StorageNetwork storage,
            WirelessEndpoint wireless) {
        this.itemId = Objects.requireNonNull(itemId, "itemId");
        this.location = Objects.requireNonNull(location, "location");
        this.energy = energy;
        this.logic = logic;
        this.environment = environment;
        this.fluidTank = fluidTank;
        this.storage = storage;
        this.wireless = wireless;
        if (energy == null
                && logic == null
                && fluidTank == null
                && storage == null
                && wireless == null) {
            throw new IllegalArgumentException(
                    "placed machine needs energy, logic, fluid, storage, and/or wireless");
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

    public Optional<WorldEnvironmentView> environment() {
        return Optional.ofNullable(environment);
    }

    public Optional<FluidTank> fluidTank() {
        return Optional.ofNullable(fluidTank);
    }

    public Optional<UUID> fluidTankId() {
        return fluidTank == null ? Optional.empty() : Optional.of(fluidTank.id());
    }

    public Optional<StorageNetwork> storage() {
        return Optional.ofNullable(storage);
    }

    public Optional<UUID> storageId() {
        return storage == null ? Optional.empty() : Optional.of(storage.id());
    }

    public Optional<WirelessEndpoint> wireless() {
        return Optional.ofNullable(wireless);
    }

    public Optional<UUID> wirelessId() {
        return wireless == null ? Optional.empty() : Optional.of(wireless.id());
    }

    public PlacementExtras snapshotExtras() {
        PlacementExtras extras = PlacementExtras.EMPTY;
        if (fluidTank != null) {
            extras = extras.withFluid(fluidTank.id(), fluidTank.content());
        }
        if (storage != null) {
            extras = extras.withStorage(storage.id());
        }
        if (wireless != null) {
            extras = extras.withWireless(wireless.id(), wireless.channelId().orElse(null));
        }
        return extras;
    }
}
