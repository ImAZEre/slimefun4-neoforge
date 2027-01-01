package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.Optional;
import java.util.function.Supplier;

import io.github.imazere.slimefun.api.energy.EnergyNode;
import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.tick.TickingMachine;

/**
 * GPS control panel: drains a trickle of energy and marks the machine as an active GPS hub
 * (waypoint listing is handled by {@code GpsGameEvents} on block interact).
 */
public final class GpsControlPanelLogic implements TickingMachine {
    private final String name;
    private final EnergyNode energy;
    private final long energyPerTick;
    private final Supplier<Optional<BlockMenu>> menu;
    private int ticks;

    public GpsControlPanelLogic(
            String name, EnergyNode energy, long energyPerTick, Supplier<Optional<BlockMenu>> menu) {
        this.name = name;
        this.energy = energy;
        this.energyPerTick = Math.max(1L, energyPerTick);
        this.menu = menu;
    }

    public String name() {
        return name;
    }

    public int ticks() {
        return ticks;
    }

    @Override
    public int tick() {
        ticks++;
        if (energy.extract(energyPerTick) >= energyPerTick) {
            menu.get();
            return 1;
        }
        return 0;
    }
}