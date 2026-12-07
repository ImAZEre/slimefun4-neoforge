package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import io.github.imazere.slimefun.api.energy.EnergyNode;
import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.machine.MachineLocation;
import io.github.imazere.slimefun.api.tick.TickingMachine;

/**
 * EXP collector: vacuum nearby experience orbs via {@link ExpVacuum}, bank points, and emit
 * {@code filled_flask_of_knowledge} every 10 stored XP (upstream ExpCollector).
 */
public final class ExpCollectorLogic implements TickingMachine {
    public static final SlimefunItemId FILLED_FLASK =
            SlimefunItemId.parse("slimefun:filled_flask_of_knowledge");
    public static final int XP_PER_FLASK = 10;

    @FunctionalInterface
    public interface ExpVacuum {
        /**
         * Collect and remove nearby experience orbs.
         *
         * @return experience points absorbed this call (0 when none)
         */
        int vacuum(MachineLocation origin, int radius);
    }

    private final String name;
    private final EnergyNode energy;
    private final long energyPerTick;
    private final int radius;
    private final Supplier<Optional<BlockMenu>> menu;
    private final Supplier<MachineLocation> location;
    private final ExpVacuum vacuum;
    private int storedExp;
    private int flasksEmitted;
    private int orbsVacuumed;

    public ExpCollectorLogic(
            String name,
            EnergyNode energy,
            long energyPerTick,
            int radius,
            Supplier<Optional<BlockMenu>> menu,
            Supplier<MachineLocation> location,
            ExpVacuum vacuum) {
        this.name = Objects.requireNonNull(name, "name");
        this.energy = Objects.requireNonNull(energy, "energy");
        this.energyPerTick = energyPerTick;
        this.radius = Math.max(1, radius);
        this.menu = Objects.requireNonNull(menu, "menu");
        this.location = Objects.requireNonNull(location, "location");
        this.vacuum = Objects.requireNonNull(vacuum, "vacuum");
    }

    public String name() {
        return name;
    }

    public int storedExp() {
        return storedExp;
    }

    public int flasksEmitted() {
        return flasksEmitted;
    }

    public int orbsVacuumed() {
        return orbsVacuumed;
    }

    /** Test helper: seed banked XP without world vacuum. */
    public void setStoredExp(int storedExp) {
        this.storedExp = Math.max(0, storedExp);
    }

    @Override
    public int tick() {
        if (energy.stored() < energyPerTick) {
            return 0;
        }
        Optional<BlockMenu> live = menu.get();
        if (live.isEmpty()) {
            return 0;
        }
        BlockMenu blockMenu = live.get();
        int absorbed = vacuum.vacuum(location.get(), radius);
        if (absorbed > 0) {
            if (energy.extract(energyPerTick) < energyPerTick) {
                return 0;
            }
            storedExp += absorbed;
            orbsVacuumed++;
        }
        int beforeFlasks = flasksEmitted;
        emitFlasks(blockMenu);
        return absorbed > 0 || flasksEmitted > beforeFlasks ? 1 : 0;
    }

    private void emitFlasks(BlockMenu menu) {
        while (storedExp >= XP_PER_FLASK) {
            if (!MenuProcessing.canFitOutput(menu, FILLED_FLASK, 1)) {
                return;
            }
            LogicalItemStack flask = LogicalItemStack.ofSlimefun(FILLED_FLASK, 1);
            if (MenuProcessing.insertOutput(menu, flask) != 0) {
                return;
            }
            storedExp -= XP_PER_FLASK;
            flasksEmitted++;
        }
    }
}
