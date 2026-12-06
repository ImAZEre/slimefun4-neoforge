package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.Objects;

import io.github.imazere.slimefun.api.energy.EnergyNode;
import io.github.imazere.slimefun.api.tick.TickingMachine;
import io.github.imazere.slimefun.api.world.WorldEnvironmentView;

/**
 * Env-aware solar generator: day rate when sky + bright light, night rate when sky but dim.
 *
 * <p>Mirrors upstream {@code SolarGenerator} day/night energy split.
 */
public final class SolarGeneratorLogic implements TickingMachine {
    private final EnergyNode energy;
    private final WorldEnvironmentView world;
    private final int x;
    private final int y;
    private final int z;
    private final long dayEnergy;
    private final long nightEnergy;
    private long generated;

    public SolarGeneratorLogic(
            EnergyNode energy,
            WorldEnvironmentView world,
            int x,
            int y,
            int z,
            long dayEnergy,
            long nightEnergy) {
        this.energy = Objects.requireNonNull(energy, "energy");
        this.world = Objects.requireNonNull(world, "world");
        this.x = x;
        this.y = y;
        this.z = z;
        if (dayEnergy < 0 || nightEnergy < 0) {
            throw new IllegalArgumentException("energy rates must be >= 0");
        }
        this.dayEnergy = dayEnergy;
        this.nightEnergy = nightEnergy;
    }

    public EnergyNode energy() {
        return energy;
    }

    public long generated() {
        return generated;
    }

    @Override
    public int tick() {
        if (!world.canSeeSky(x, y, z)) {
            return 0;
        }
        int light = world.lightLevel(x, y, z).orElse(15);
        long rate = light >= 12 ? dayEnergy : nightEnergy;
        if (rate <= 0) {
            return 0;
        }
        long inserted = energy.insert(rate);
        if (inserted <= 0) {
            return 0;
        }
        generated += inserted;
        return 1;
    }
}
