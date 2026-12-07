package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.Objects;
import java.util.function.Supplier;

import io.github.imazere.slimefun.api.energy.EnergyNetwork;
import io.github.imazere.slimefun.api.machine.MachineLocation;
import io.github.imazere.slimefun.api.tick.TickingMachine;

/**
 * Energy regulator that also pushes leftover SF network energy into adjacent FE neighbors.
 */
public final class FePushRegulatorLogic implements TickingMachine {
    private final EnergyRegulatorLogic inner;
    private final Supplier<MachineLocation> location;
    private final long fePushBudget;
    private long fePushed;

    public FePushRegulatorLogic(
            String name,
            EnergyNetwork network,
            long maxPerSource,
            Supplier<MachineLocation> location,
            long fePushBudget) {
        this.inner = new EnergyRegulatorLogic(name, network, maxPerSource);
        this.location = Objects.requireNonNull(location, "location");
        this.fePushBudget = Math.max(0L, fePushBudget);
    }

    public long fePushed() {
        return fePushed;
    }

    public long distributed() {
        return inner.distributed();
    }

    @Override
    public int tick() {
        int worked = inner.tick();
        if (fePushBudget <= 0L) {
            return worked;
        }
        long accepted = WorldActionHooks.feNeighborPush().push(location.get(), fePushBudget);
        if (accepted > 0L) {
            fePushed += accepted;
            return 1;
        }
        return worked;
    }
}
