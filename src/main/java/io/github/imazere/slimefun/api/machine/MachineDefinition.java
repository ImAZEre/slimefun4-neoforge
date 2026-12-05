package io.github.imazere.slimefun.api.machine;

import java.util.Objects;
import java.util.Optional;

import io.github.imazere.slimefun.api.energy.EnergyNodeType;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.network.NetworkChannelType;
import io.github.imazere.slimefun.api.network.WirelessEndpoint;
import io.github.imazere.slimefun.api.tick.TickingMachine;

/**
 * Declares how a Slimefun item behaves when placed in the world.
 *
 * <p>Register via {@link MachineDefinitionRegistry}. Binding a NeoForge machine block for the same
 * id causes place/load to spawn an energy node and/or ticker through {@link WorldMachineTracker}.
 */
public final class MachineDefinition {
    private final SlimefunItemId id;
    private final EnergyNodeType energyType;
    private final long energyCapacity;
    private final LogicFactory logicFactory;
    private final Long fluidCapacityMb;
    private final String acceptedFluidId;
    private final Long storageCapacity;
    private final NetworkChannelType wirelessType;
    private final WirelessEndpoint.Role wirelessRole;

    private MachineDefinition(
            SlimefunItemId id,
            EnergyNodeType energyType,
            long energyCapacity,
            LogicFactory logicFactory,
            Long fluidCapacityMb,
            String acceptedFluidId,
            Long storageCapacity,
            NetworkChannelType wirelessType,
            WirelessEndpoint.Role wirelessRole) {
        this.id = Objects.requireNonNull(id, "id");
        this.energyType = energyType;
        this.energyCapacity = energyCapacity;
        this.logicFactory = logicFactory;
        this.fluidCapacityMb = fluidCapacityMb;
        this.acceptedFluidId = acceptedFluidId;
        this.storageCapacity = storageCapacity;
        this.wirelessType = wirelessType;
        this.wirelessRole = wirelessRole;
        if (energyType != null && energyCapacity < 0) {
            throw new IllegalArgumentException("energyCapacity must be >= 0");
        }
        if (energyType == null && energyCapacity != 0) {
            throw new IllegalArgumentException("energyCapacity requires an energy type");
        }
        if (fluidCapacityMb != null && fluidCapacityMb < 0) {
            throw new IllegalArgumentException("fluidCapacityMb must be >= 0");
        }
        if (storageCapacity != null && storageCapacity < 0) {
            throw new IllegalArgumentException("storageCapacity must be >= 0");
        }
        if ((wirelessType == null) != (wirelessRole == null)) {
            throw new IllegalArgumentException("wirelessType and wirelessRole must be set together");
        }
    }

    public static Builder builder(SlimefunItemId id) {
        return new Builder(id);
    }

    public SlimefunItemId id() {
        return id;
    }

    public Optional<EnergyNodeType> energyType() {
        return Optional.ofNullable(energyType);
    }

    public long energyCapacity() {
        return energyCapacity;
    }

    public boolean hasEnergy() {
        return energyType != null;
    }

    public Optional<LogicFactory> logicFactory() {
        return Optional.ofNullable(logicFactory);
    }

    public boolean hasLogic() {
        return logicFactory != null;
    }

    public boolean hasFluidTank() {
        return fluidCapacityMb != null;
    }

    public long fluidCapacityMb() {
        return fluidCapacityMb == null ? 0L : fluidCapacityMb;
    }

    public Optional<String> acceptedFluidId() {
        return Optional.ofNullable(acceptedFluidId);
    }

    public boolean hasStorage() {
        return storageCapacity != null;
    }

    public long storageCapacity() {
        return storageCapacity == null ? 0L : storageCapacity;
    }

    public boolean hasWireless() {
        return wirelessType != null;
    }

    public Optional<NetworkChannelType> wirelessType() {
        return Optional.ofNullable(wirelessType);
    }

    public Optional<WirelessEndpoint.Role> wirelessRole() {
        return Optional.ofNullable(wirelessRole);
    }

    /**
     * Creates a per-placement {@link TickingMachine} from world context.
     */
    @FunctionalInterface
    public interface LogicFactory {
        TickingMachine create(PlacedMachineContext context);
    }

    public static final class Builder {
        private final SlimefunItemId id;
        private EnergyNodeType energyType;
        private long energyCapacity;
        private LogicFactory logicFactory;
        private Long fluidCapacityMb;
        private String acceptedFluidId;
        private Long storageCapacity;
        private NetworkChannelType wirelessType;
        private WirelessEndpoint.Role wirelessRole;

        private Builder(SlimefunItemId id) {
            this.id = Objects.requireNonNull(id, "id");
        }

        public Builder energy(EnergyNodeType type, long capacity) {
            this.energyType = Objects.requireNonNull(type, "type");
            if (capacity < 0) {
                throw new IllegalArgumentException("capacity must be >= 0");
            }
            this.energyCapacity = capacity;
            return this;
        }

        public Builder logic(LogicFactory factory) {
            this.logicFactory = Objects.requireNonNull(factory, "factory");
            return this;
        }

        public Builder fluidTank(long capacityMb) {
            return fluidTank(capacityMb, null);
        }

        public Builder fluidTank(long capacityMb, String acceptedFluidId) {
            if (capacityMb < 0) {
                throw new IllegalArgumentException("capacityMb must be >= 0");
            }
            this.fluidCapacityMb = capacityMb;
            this.acceptedFluidId =
                    acceptedFluidId == null || acceptedFluidId.isBlank()
                            ? null
                            : acceptedFluidId.trim();
            return this;
        }

        public Builder storage(long capacity) {
            if (capacity < 0) {
                throw new IllegalArgumentException("capacity must be >= 0");
            }
            this.storageCapacity = capacity;
            return this;
        }

        public Builder wireless(NetworkChannelType type, WirelessEndpoint.Role role) {
            this.wirelessType = Objects.requireNonNull(type, "type");
            this.wirelessRole = Objects.requireNonNull(role, "role");
            return this;
        }

        public MachineDefinition build() {
            if (energyType == null
                    && logicFactory == null
                    && fluidCapacityMb == null
                    && storageCapacity == null
                    && wirelessType == null) {
                throw new IllegalStateException(
                        "MachineDefinition for "
                                + id
                                + " needs energy, logic, fluid, storage, and/or wireless");
            }
            return new MachineDefinition(
                    id,
                    energyType,
                    energyCapacity,
                    logicFactory,
                    fluidCapacityMb,
                    acceptedFluidId,
                    storageCapacity,
                    wirelessType,
                    wirelessRole);
        }
    }
}
