package io.github.imazere.slimefun.api.machine;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import io.github.imazere.slimefun.api.energy.EnergyNode;
import io.github.imazere.slimefun.api.fluid.FluidTank;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.network.StorageNetwork;
import io.github.imazere.slimefun.api.network.WirelessEndpoint;
import io.github.imazere.slimefun.api.world.WorldEnvironmentView;

/**
 * Context passed to {@link MachineDefinition.LogicFactory} when a machine is spawned in the world.
 */
public final class PlacedMachineContext {
    private final SlimefunItemId itemId;
    private final MachineLocation location;
    private final EnergyNode energy;
    private final WorldEnvironmentView environment;
    private final FluidTank fluidTank;
    private final StorageNetwork storage;
    private final WirelessEndpoint wireless;

    public PlacedMachineContext(SlimefunItemId itemId, MachineLocation location, EnergyNode energy) {
        this(itemId, location, energy, null, null, null, null);
    }

    public PlacedMachineContext(
            SlimefunItemId itemId,
            MachineLocation location,
            EnergyNode energy,
            WorldEnvironmentView environment) {
        this(itemId, location, energy, environment, null, null, null);
    }

    public PlacedMachineContext(
            SlimefunItemId itemId,
            MachineLocation location,
            EnergyNode energy,
            WorldEnvironmentView environment,
            FluidTank fluidTank,
            StorageNetwork storage,
            WirelessEndpoint wireless) {
        this.itemId = Objects.requireNonNull(itemId, "itemId");
        this.location = Objects.requireNonNull(location, "location");
        this.energy = energy;
        this.environment = environment;
        this.fluidTank = fluidTank;
        this.storage = storage;
        this.wireless = wireless;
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

    /**
     * Live or stub world environment for generators (water / weather / sky). Empty when placed
     * offline without a view.
     */
    public Optional<WorldEnvironmentView> environment() {
        return Optional.ofNullable(environment);
    }

    /**
     * @throws IllegalStateException if no environment view was supplied at place time
     */
    public WorldEnvironmentView requireEnvironment() {
        if (environment == null) {
            throw new IllegalStateException("Machine " + itemId + " has no environment view");
        }
        return environment;
    }

    public Optional<FluidTank> fluidTank() {
        return Optional.ofNullable(fluidTank);
    }

    public Optional<UUID> fluidTankId() {
        return fluidTank == null ? Optional.empty() : Optional.of(fluidTank.id());
    }

    public FluidTank requireFluidTank() {
        if (fluidTank == null) {
            throw new IllegalStateException("Machine " + itemId + " has no fluid tank");
        }
        return fluidTank;
    }

    public Optional<StorageNetwork> storage() {
        return Optional.ofNullable(storage);
    }

    public Optional<UUID> storageId() {
        return storage == null ? Optional.empty() : Optional.of(storage.id());
    }

    public StorageNetwork requireStorage() {
        if (storage == null) {
            throw new IllegalStateException("Machine " + itemId + " has no storage network");
        }
        return storage;
    }

    public Optional<WirelessEndpoint> wireless() {
        return Optional.ofNullable(wireless);
    }

    public Optional<UUID> wirelessId() {
        return wireless == null ? Optional.empty() : Optional.of(wireless.id());
    }

    public WirelessEndpoint requireWireless() {
        if (wireless == null) {
            throw new IllegalStateException("Machine " + itemId + " has no wireless endpoint");
        }
        return wireless;
    }
}
