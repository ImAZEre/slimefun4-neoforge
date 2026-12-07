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
 * Produce collector: when a matching container (bucket/bowl) is in INPUT and {@link AnimalProbe}
 * reports a nearby adult animal, convert the container into milk / mushroom stew.
 */
public final class ProduceCollectorLogic implements TickingMachine {
    public enum ProduceKind {
        MILK,
        MUSHROOM_STEW
    }

    @FunctionalInterface
    public interface AnimalProbe {
        /** @return true when a matching adult animal is within range of {@code origin} */
        boolean hasAnimal(MachineLocation origin, int radius, ProduceKind kind);
    }

    private final String name;
    private final EnergyNode energy;
    private final long energyPerTick;
    private final int ticksPerCycle;
    private final int radius;
    private final Supplier<Optional<BlockMenu>> menu;
    private final Supplier<MachineLocation> location;
    private final AnimalProbe probe;
    private int progress;
    private int collected;

    public ProduceCollectorLogic(
            String name,
            EnergyNode energy,
            long energyPerTick,
            int ticksPerCycle,
            int radius,
            Supplier<Optional<BlockMenu>> menu,
            Supplier<MachineLocation> location,
            AnimalProbe probe) {
        this.name = Objects.requireNonNull(name, "name");
        this.energy = Objects.requireNonNull(energy, "energy");
        this.energyPerTick = energyPerTick;
        this.ticksPerCycle = Math.max(1, ticksPerCycle);
        this.radius = Math.max(1, radius);
        this.menu = Objects.requireNonNull(menu, "menu");
        this.location = Objects.requireNonNull(location, "location");
        this.probe = Objects.requireNonNull(probe, "probe");
    }

    public String name() {
        return name;
    }

    public int collected() {
        return collected;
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
        MachineLocation origin = location.get();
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
            ProduceKind kind = kindForContainer(vanilla.get());
            if (kind == null) {
                continue;
            }
            LogicalItemStack output = outputFor(kind);
            if (!canFitVanillaOutput(blockMenu, output)) {
                continue;
            }
            if (!probe.hasAnimal(origin, radius, kind)) {
                continue;
            }
            int left = stack.count() - 1;
            blockMenu.set(slot, left <= 0 ? LogicalItemStack.EMPTY : stack.withCount(left));
            if (MenuProcessing.insertOutput(blockMenu, output) != 0) {
                // Restore container if output somehow failed after the fit probe.
                blockMenu.set(slot, stack);
                return 1;
            }
            collected++;
            return 1;
        }
        return 1;
    }

    private static boolean canFitVanillaOutput(BlockMenu menu, LogicalItemStack probe) {
        for (int slot = 0; slot < menu.size(); slot++) {
            var spec = menu.preset().slot(slot);
            if (spec.isEmpty()) {
                continue;
            }
            MenuSlotRole role = spec.get().role();
            if (role != MenuSlotRole.OUTPUT && role != MenuSlotRole.BOTH) {
                continue;
            }
            LogicalItemStack current = menu.get(slot);
            if (current.isEmpty()) {
                return true;
            }
            if (current.sameItem(probe) && current.count() < 64) {
                return true;
            }
        }
        return false;
    }

    private static ProduceKind kindForContainer(String vanillaId) {
        return switch (vanillaId) {
            case "minecraft:bucket" -> ProduceKind.MILK;
            case "minecraft:bowl" -> ProduceKind.MUSHROOM_STEW;
            default -> null;
        };
    }

    private static LogicalItemStack outputFor(ProduceKind kind) {
        return switch (kind) {
            case MILK -> LogicalItemStack.ofVanilla("minecraft:milk_bucket", 1);
            case MUSHROOM_STEW -> LogicalItemStack.ofVanilla("minecraft:mushroom_stew", 1);
        };
    }
}
