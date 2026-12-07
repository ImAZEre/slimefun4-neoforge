package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import io.github.imazere.slimefun.api.energy.EnergyNode;
import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.inventory.MenuSlotRole;
import io.github.imazere.slimefun.api.machine.MachineLocation;
import io.github.imazere.slimefun.api.tick.TickingMachine;

/**
 * Block placer: each completed cycle extracts one INPUT stack and asks {@link PlaceActor} to place
 * it adjacent to the machine.
 */
public final class BlockPlacerLogic implements TickingMachine {
    @FunctionalInterface
    public interface PlaceActor {
        /** @return {@code true} when the world accepted the placement */
        boolean place(MachineLocation origin, LogicalItemStack stack);
    }

    private final String name;
    private final EnergyNode energy;
    private final long energyPerTick;
    private final int ticksPerCycle;
    private final Supplier<Optional<BlockMenu>> menu;
    private final Supplier<MachineLocation> location;
    private final PlaceActor actor;
    private int progress;
    private int placed;

    public BlockPlacerLogic(
            String name,
            EnergyNode energy,
            long energyPerTick,
            int ticksPerCycle,
            Supplier<Optional<BlockMenu>> menu,
            Supplier<MachineLocation> location,
            PlaceActor actor) {
        this.name = Objects.requireNonNull(name, "name");
        this.energy = Objects.requireNonNull(energy, "energy");
        this.energyPerTick = energyPerTick;
        this.ticksPerCycle = Math.max(1, ticksPerCycle);
        this.menu = Objects.requireNonNull(menu, "menu");
        this.location = Objects.requireNonNull(location, "location");
        this.actor = Objects.requireNonNull(actor, "actor");
    }

    public String name() {
        return name;
    }

    public int placed() {
        return placed;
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
        BlockMenu blockMenu = live.get();
        Optional<LogicalItemStack> found = blockMenu.findFirst(MenuSlotRole.INPUT)
                .or(() -> blockMenu.findFirst(MenuSlotRole.BOTH));
        if (found.isEmpty() || found.get().isEmpty()) {
            return 1;
        }
        LogicalItemStack stack = found.get();
        LogicalItemStack one = stack.withCount(1);
        if (!actor.place(location.get(), one)) {
            return 1;
        }
        int left = stack.count() - 1;
        for (int slot = 0; slot < blockMenu.size(); slot++) {
            var spec = blockMenu.preset().slot(slot);
            if (spec.isEmpty()) {
                continue;
            }
            MenuSlotRole role = spec.get().role();
            if (role != MenuSlotRole.INPUT && role != MenuSlotRole.BOTH) {
                continue;
            }
            LogicalItemStack current = blockMenu.get(slot);
            if (!current.sameItem(stack)) {
                continue;
            }
            blockMenu.set(slot, left <= 0 ? LogicalItemStack.EMPTY : current.withCount(left));
            break;
        }
        placed++;
        return 1;
    }
}
