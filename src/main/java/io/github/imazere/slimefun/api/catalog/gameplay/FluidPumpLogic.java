package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import io.github.imazere.slimefun.api.energy.EnergyNode;
import io.github.imazere.slimefun.api.fluid.FluidStack;
import io.github.imazere.slimefun.api.fluid.FluidTank;
import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.inventory.MenuSlotRole;
import io.github.imazere.slimefun.api.machine.MachineLocation;
import io.github.imazere.slimefun.api.tick.TickingMachine;

/**
 * Fluid pump: drain a bucket from INPUT into the machine fluid tank (or void into world via hook).
 */
public final class FluidPumpLogic implements TickingMachine {
    @FunctionalInterface
    public interface PumpActor {
        /** Drain world fluid at/near origin into {@code tank}; return mB inserted. */
        long pumpWorld(MachineLocation origin, FluidTank tank);
    }

    private final String name;
    private final EnergyNode energy;
    private final long energyPerTick;
    private final int ticksPerCycle;
    private final Supplier<Optional<BlockMenu>> menu;
    private final Supplier<Optional<FluidTank>> tank;
    private final Supplier<MachineLocation> location;
    private final PumpActor actor;
    private int progress;
    private int pumped;

    public FluidPumpLogic(
            String name,
            EnergyNode energy,
            long energyPerTick,
            int ticksPerCycle,
            Supplier<Optional<BlockMenu>> menu,
            Supplier<Optional<FluidTank>> tank,
            Supplier<MachineLocation> location,
            PumpActor actor) {
        this.name = Objects.requireNonNull(name, "name");
        this.energy = Objects.requireNonNull(energy, "energy");
        this.energyPerTick = energyPerTick;
        this.ticksPerCycle = Math.max(1, ticksPerCycle);
        this.menu = Objects.requireNonNull(menu, "menu");
        this.tank = Objects.requireNonNull(tank, "tank");
        this.location = Objects.requireNonNull(location, "location");
        this.actor = Objects.requireNonNull(actor, "actor");
    }

    public String name() {
        return name;
    }

    public int pumped() {
        return pumped;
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
        Optional<FluidTank> liveTank = tank.get();
        if (liveTank.isPresent()) {
            long moved = actor.pumpWorld(location.get(), liveTank.get());
            if (moved > 0) {
                pumped++;
                return 1;
            }
        }
        Optional<BlockMenu> live = menu.get();
        if (live.isEmpty() || liveTank.isEmpty()) {
            return 1;
        }
        // Bucket → tank logical path.
        BlockMenu blockMenu = live.get();
        for (int slot = 0; slot < blockMenu.size(); slot++) {
            var spec = blockMenu.preset().slot(slot);
            if (spec.isEmpty()) {
                continue;
            }
            MenuSlotRole role = spec.get().role();
            if (role != MenuSlotRole.INPUT && role != MenuSlotRole.BOTH) {
                continue;
            }
            LogicalItemStack stack = blockMenu.get(slot);
            Optional<String> vanilla = stack.vanillaItemId();
            if (vanilla.isEmpty()) {
                continue;
            }
            String fluidId = fluidFromBucket(vanilla.get());
            if (fluidId == null) {
                continue;
            }
            long inserted = liveTank.get().insert(FluidStack.of(fluidId, 1000));
            if (inserted <= 0L) {
                return 1;
            }
            int left = stack.count() - 1;
            blockMenu.set(slot, left <= 0 ? LogicalItemStack.EMPTY : stack.withCount(left));
            MenuProcessing.insertOutput(blockMenu, LogicalItemStack.ofVanilla("minecraft:bucket", 1));
            pumped++;
            return 1;
        }
        return 1;
    }

    private static String fluidFromBucket(String bucketId) {
        return switch (bucketId) {
            case "minecraft:water_bucket" -> "minecraft:water";
            case "minecraft:lava_bucket" -> "minecraft:lava";
            default -> null;
        };
    }
}
