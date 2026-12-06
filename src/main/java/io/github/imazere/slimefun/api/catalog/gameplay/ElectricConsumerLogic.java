package io.github.imazere.slimefun.api.catalog.gameplay;

import io.github.imazere.slimefun.api.energy.EnergyNode;
import io.github.imazere.slimefun.api.tick.TickingMachine;

/** Generic logical electric consumer for core Slimefun machines. */
public final class ElectricConsumerLogic implements TickingMachine {
    private final EnergyNode energy;
    private final long energyPerTick;
    private final int ticksPerCycle;
    private final String name;
    private int progress;
    private int cycles;

    public ElectricConsumerLogic(String name, EnergyNode energy, long energyPerTick, int ticksPerCycle) {
        this.name = name;
        this.energy = energy;
        this.energyPerTick = energyPerTick;
        this.ticksPerCycle = Math.max(1, ticksPerCycle);
    }

    public String name() {
        return name;
    }

    public EnergyNode energy() {
        return energy;
    }

    public int cycles() {
        return cycles;
    }

    @Override
    public int tick() {
        if (energy.extract(energyPerTick) < energyPerTick) {
            return 0;
        }
        progress++;
        if (progress >= ticksPerCycle) {
            progress = 0;
            cycles++;
        }
        return 1;
    }
}
