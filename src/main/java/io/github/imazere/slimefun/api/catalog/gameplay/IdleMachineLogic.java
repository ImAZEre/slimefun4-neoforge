package io.github.imazere.slimefun.api.catalog.gameplay;

import io.github.imazere.slimefun.api.tick.TickingMachine;

/**
 * Placeholder ticker for placeable machines that do not consume SF energy yet (GPS panels, miners,
 * block placer, …). Keeps the machine attached and budget-visible.
 */
public final class IdleMachineLogic implements TickingMachine {
    private final String name;
    private int ticks;

    public IdleMachineLogic(String name) {
        this.name = name;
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
        return 0;
    }
}
