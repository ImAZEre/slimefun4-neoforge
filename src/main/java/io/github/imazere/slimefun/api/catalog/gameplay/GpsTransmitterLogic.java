package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import io.github.imazere.slimefun.api.energy.EnergyNode;
import io.github.imazere.slimefun.api.gps.GpsComplexityPool;
import io.github.imazere.slimefun.api.tick.TickingMachine;

/**
 * GPS transmitter: while powered, contributes complexity into the owner's pool.
 */
public final class GpsTransmitterLogic implements TickingMachine {
    private final String name;
    private final EnergyNode energy;
    private final long energyPerTick;
    private final long complexityPerTick;
    private final GpsComplexityPool pool;
    private final Supplier<Optional<UUID>> owner;
    private int ticks;
    private long contributed;

    public GpsTransmitterLogic(
            String name,
            EnergyNode energy,
            long energyPerTick,
            long complexityPerTick,
            GpsComplexityPool pool,
            Supplier<Optional<UUID>> owner) {
        this.name = Objects.requireNonNull(name, "name");
        this.energy = Objects.requireNonNull(energy, "energy");
        this.energyPerTick = energyPerTick;
        this.complexityPerTick = Math.max(0L, complexityPerTick);
        this.pool = Objects.requireNonNull(pool, "pool");
        this.owner = Objects.requireNonNull(owner, "owner");
    }

    public String name() {
        return name;
    }

    public long contributed() {
        return contributed;
    }

    public int ticks() {
        return ticks;
    }

    @Override
    public int tick() {
        if (complexityPerTick <= 0L) {
            return 0;
        }
        if (energy.extract(energyPerTick) < energyPerTick) {
            return 0;
        }
        Optional<UUID> ownerId = owner.get();
        if (ownerId.isEmpty()) {
            return 1;
        }
        pool.add(ownerId.get(), complexityPerTick);
        contributed += complexityPerTick;
        ticks++;
        return 1;
    }
}
