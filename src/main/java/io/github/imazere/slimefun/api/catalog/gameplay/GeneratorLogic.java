package io.github.imazere.slimefun.api.catalog.gameplay;

import io.github.imazere.slimefun.api.energy.EnergyNode;
import io.github.imazere.slimefun.api.tick.TickingMachine;

/** Logical generator: inserts energy each tick. */
public final class GeneratorLogic implements TickingMachine {
    private final EnergyNode energy;
    private final long energyPerTick;
    private final String name;
    private int ticks;

    public GeneratorLogic(String name, EnergyNode energy, long energyPerTick) {
        this.name = name;
        this.energy = energy;
        this.energyPerTick = energyPerTick;
    }

    public String name() {
        return name;
    }

    public EnergyNode energy() {
        return energy;
    }

    public int ticks() {
        return ticks;
    }

    @Override
    public int tick() {
        energy.insert(energyPerTick);
        ticks++;
        return 1;
    }
}
