package io.github.imazere.slimefun.api.machine;

import java.util.Objects;
import java.util.Optional;

import io.github.imazere.slimefun.api.energy.EnergyNodeType;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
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

    private MachineDefinition(
            SlimefunItemId id, EnergyNodeType energyType, long energyCapacity, LogicFactory logicFactory) {
        this.id = Objects.requireNonNull(id, "id");
        this.energyType = energyType;
        this.energyCapacity = energyCapacity;
        this.logicFactory = logicFactory;
        if (energyType != null && energyCapacity < 0) {
            throw new IllegalArgumentException("energyCapacity must be >= 0");
        }
        if (energyType == null && energyCapacity != 0) {
            throw new IllegalArgumentException("energyCapacity requires an energy type");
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

        public MachineDefinition build() {
            if (energyType == null && logicFactory == null) {
                throw new IllegalStateException(
                        "MachineDefinition for " + id + " needs energy and/or logic");
            }
            return new MachineDefinition(id, energyType, energyCapacity, logicFactory);
        }
    }
}
