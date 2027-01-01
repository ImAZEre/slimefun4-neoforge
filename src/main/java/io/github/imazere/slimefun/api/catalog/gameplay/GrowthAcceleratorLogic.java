package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import io.github.imazere.slimefun.api.energy.EnergyNode;
import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.machine.MachineLocation;
import io.github.imazere.slimefun.api.tick.TickingMachine;

/**
 * Crop / tree / animal growth accelerator: each cycle asks {@link GrowthActor} to advance nearby
 * growth targets within {@code radius}.
 */
public final class GrowthAcceleratorLogic implements TickingMachine {
    public enum Mode {
        CROP,
        TREE,
        ANIMAL,
        /** Upstream auto breeder: love mode on one adult, not baby aging. */
        AUTO_BREED
    }

    @FunctionalInterface
    public interface GrowthActor {
        /** @return number of targets accelerated */
        int accelerate(MachineLocation origin, int radius, Mode mode);
    }

    private final String name;
    private final EnergyNode energy;
    private final long energyPerTick;
    private final int ticksPerCycle;
    private final int radius;
    private final Mode mode;
    private final Supplier<Optional<BlockMenu>> menu;
    private final Supplier<MachineLocation> location;
    private final GrowthActor actor;
    private int progress;
    private int accelerated;

    public GrowthAcceleratorLogic(
            String name,
            EnergyNode energy,
            long energyPerTick,
            int ticksPerCycle,
            int radius,
            Mode mode,
            Supplier<Optional<BlockMenu>> menu,
            Supplier<MachineLocation> location,
            GrowthActor actor) {
        this.name = Objects.requireNonNull(name, "name");
        this.energy = Objects.requireNonNull(energy, "energy");
        this.energyPerTick = energyPerTick;
        this.ticksPerCycle = Math.max(1, ticksPerCycle);
        this.radius = Math.max(1, radius);
        this.mode = Objects.requireNonNull(mode, "mode");
        this.menu = Objects.requireNonNull(menu, "menu");
        this.location = Objects.requireNonNull(location, "location");
        this.actor = Objects.requireNonNull(actor, "actor");
    }

    public String name() {
        return name;
    }

    public int accelerated() {
        return accelerated;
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
        Optional<BlockMenu> liveMenu = menu.get();
        if (liveMenu.isEmpty() || !hasAcceleratorFuel(liveMenu.get())) {
            return 1;
        }
        int count = actor.accelerate(location.get(), radius, mode);
        if (count > 0) {
            accelerated += count;
            consumeAcceleratorFuel(liveMenu.get(), count);
        }
        return 1;
    }

    private boolean hasAcceleratorFuel(BlockMenu liveMenu) {
        String fuelPrefix = mode == Mode.ANIMAL || mode == Mode.AUTO_BREED ? "organic_food" : "fertilizer";
        for (int slot : MenuProcessing.inputSlotIndices(liveMenu)) {
            var stack = liveMenu.get(slot);
            if (!stack.isEmpty()
                    && stack.slimefunId()
                            .map(id -> id.path().startsWith(fuelPrefix))
                            .orElse(false)) {
                return true;
            }
        }
        return false;
    }

    private void consumeAcceleratorFuel(BlockMenu liveMenu, int times) {
        if (liveMenu == null || times <= 0) {
            return;
        }
        String fuelPrefix = mode == Mode.ANIMAL || mode == Mode.AUTO_BREED ? "organic_food" : "fertilizer";
        int remaining = times;
        for (int slot : MenuProcessing.inputSlotIndices(liveMenu)) {
            while (remaining > 0) {
                var stack = liveMenu.get(slot);
                if (stack.isEmpty()) {
                    break;
                }
                var id = stack.slimefunId().map(io.github.imazere.slimefun.api.item.SlimefunItemId::path).orElse("");
                if (!id.startsWith(fuelPrefix)) {
                    break;
                }
                int take = Math.min(remaining, stack.count());
                liveMenu.set(slot, stack.withCount(stack.count() - take));
                remaining -= take;
            }
            if (remaining <= 0) {
                return;
            }
        }
    }
}
