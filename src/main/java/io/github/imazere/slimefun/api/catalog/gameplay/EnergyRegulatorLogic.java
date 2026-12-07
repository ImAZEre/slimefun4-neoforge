package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.Objects;

import io.github.imazere.slimefun.api.energy.EnergyNetwork;
import io.github.imazere.slimefun.api.tick.TickingMachine;

/**
 * Energy regulator ticker: redistributes stored generator/capacitor energy into reachable consumers
 * via {@link EnergyNetwork#distribute(long)}.
 */
public final class EnergyRegulatorLogic implements TickingMachine {
    /** Default joules a regulator may push from each source per tick. */
    public static final long DEFAULT_MAX_PER_SOURCE = 16_384L;

    private final String name;
    private final EnergyNetwork network;
    private final long maxPerSource;
    private long distributed;
    private int ticks;

    public EnergyRegulatorLogic(String name, EnergyNetwork network) {
        this(name, network, DEFAULT_MAX_PER_SOURCE);
    }

    public EnergyRegulatorLogic(String name, EnergyNetwork network, long maxPerSource) {
        this.name = Objects.requireNonNull(name, "name");
        this.network = Objects.requireNonNull(network, "network");
        if (maxPerSource < 0) {
            throw new IllegalArgumentException("maxPerSource must be >= 0");
        }
        this.maxPerSource = maxPerSource;
    }

    public String name() {
        return name;
    }

    public long distributed() {
        return distributed;
    }

    public int ticks() {
        return ticks;
    }

    public long maxPerSource() {
        return maxPerSource;
    }

    @Override
    public int tick() {
        ticks++;
        long moved = network.distribute(maxPerSource);
        if (moved > 0) {
            distributed += moved;
            return 1;
        }
        return 0;
    }
}
