package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import io.github.imazere.slimefun.api.android.AndroidWorldActor;
import io.github.imazere.slimefun.api.energy.EnergyNode;
import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.machine.MachineLocation;
import io.github.imazere.slimefun.api.tick.TickingMachine;

/**
 * Industrial miner: drains energy, digs a horizontal plane around the machine via
 * {@link AndroidWorldActor}, and inserts a loot stack into OUTPUT when dig succeeds.
 */
public final class IndustrialMinerLogic implements TickingMachine {
    private final String name;
    private final EnergyNode energy;
    private final long energyPerTick;
    private final int ticksPerCycle;
    private final int radius;
    private final Supplier<Optional<BlockMenu>> menu;
    private final Supplier<MachineLocation> location;
    private AndroidWorldActor actor;
    private final Supplier<LogicalItemStack> loot;
    private int progress;
    private int mined;
    private int cursor;

    public IndustrialMinerLogic(
            String name,
            EnergyNode energy,
            long energyPerTick,
            int ticksPerCycle,
            int radius,
            Supplier<Optional<BlockMenu>> menu,
            Supplier<MachineLocation> location,
            AndroidWorldActor actor,
            Supplier<LogicalItemStack> loot) {
        this.name = Objects.requireNonNull(name, "name");
        this.energy = Objects.requireNonNull(energy, "energy");
        this.energyPerTick = energyPerTick;
        this.ticksPerCycle = Math.max(1, ticksPerCycle);
        this.radius = Math.max(1, radius);
        this.menu = Objects.requireNonNull(menu, "menu");
        this.location = Objects.requireNonNull(location, "location");
        this.actor = Objects.requireNonNull(actor, "actor");
        this.loot = Objects.requireNonNull(loot, "loot");
    }

    public void setWorldActor(AndroidWorldActor actor) {
        this.actor = Objects.requireNonNull(actor, "actor");
    }

    public String name() {
        return name;
    }

    public int mined() {
        return mined;
    }

    public int radius() {
        return radius;
    }

    @Override
    public int tick() {
        if (energy.extract(energyPerTick) < energyPerTick) {
            return 0;
        }
        progress++;
        if (progress < ticksPerCycle) {
            return 1;
        }
        progress = 0;
        Optional<BlockMenu> live = menu.get();
        if (live.isEmpty()) {
            return 1;
        }
        MachineLocation loc = location.get();
        int ox = loc.x().orElse(0);
        int oy = loc.y().orElse(64);
        int oz = loc.z().orElse(0);
        int span = radius * 2 + 1;
        int cells = span * span;
        for (int attempt = 0; attempt < cells; attempt++) {
            int index = Math.floorMod(cursor + attempt, cells);
            int dx = (index % span) - radius;
            int dz = (index / span) - radius;
            if (dx == 0 && dz == 0) {
                continue;
            }
            AndroidWorldActor.Pos digAt = new AndroidWorldActor.Pos(ox + dx, oy - 1, oz + dz);
            if (!actor.dig(digAt)) {
                continue;
            }
            cursor = Math.floorMod(index + 1, cells);
            LogicalItemStack drop = loot.get();
            if (drop != null && !drop.isEmpty()) {
                MenuProcessing.insertOutput(live.get(), drop);
            }
            mined++;
            return 1;
        }
        cursor = Math.floorMod(cursor + 1, cells);
        return 1;
    }
}
