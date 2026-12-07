package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

import io.github.imazere.slimefun.api.energy.EnergyNode;
import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.inventory.MenuSlotRole;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.tick.TickingMachine;

/**
 * Generator that only inserts energy while burning fuel pulled from INPUT slots.
 */
public final class FuelGeneratorLogic implements TickingMachine {
    private final String name;
    private final EnergyNode energy;
    private final long energyPerTick;
    private final int burnTicksPerFuel;
    private final Set<String> acceptedFuelKeys;
    private final Supplier<Optional<BlockMenu>> menu;
    private int burnRemaining;
    private int ticks;
    private int fuelsBurned;

    public FuelGeneratorLogic(
            String name,
            EnergyNode energy,
            long energyPerTick,
            int burnTicksPerFuel,
            Set<String> acceptedFuelKeys,
            Supplier<Optional<BlockMenu>> menu) {
        this.name = Objects.requireNonNull(name, "name");
        this.energy = Objects.requireNonNull(energy, "energy");
        this.energyPerTick = energyPerTick;
        this.burnTicksPerFuel = Math.max(1, burnTicksPerFuel);
        this.acceptedFuelKeys = Set.copyOf(Objects.requireNonNull(acceptedFuelKeys, "acceptedFuelKeys"));
        this.menu = Objects.requireNonNull(menu, "menu");
    }

    public String name() {
        return name;
    }

    public EnergyNode energy() {
        return energy;
    }

    public int ticks() {
        return ticks;
    }

    public int fuelsBurned() {
        return fuelsBurned;
    }

    public int burnRemaining() {
        return burnRemaining;
    }

    @Override
    public int tick() {
        if (burnRemaining <= 0 && !tryIgnite()) {
            return 0;
        }
        energy.insert(energyPerTick);
        burnRemaining--;
        ticks++;
        return 1;
    }

    private boolean tryIgnite() {
        Optional<BlockMenu> live = menu.get();
        if (live.isEmpty()) {
            return false;
        }
        BlockMenu blockMenu = live.get();
        for (int slot = 0; slot < blockMenu.size(); slot++) {
            var spec = blockMenu.preset().slot(slot);
            if (spec.isEmpty() || spec.get().role() == MenuSlotRole.DECORATION) {
                continue;
            }
            if (spec.get().role() != MenuSlotRole.INPUT && spec.get().role() != MenuSlotRole.BOTH) {
                continue;
            }
            LogicalItemStack stack = blockMenu.get(slot);
            if (stack.isEmpty() || !isAccepted(stack)) {
                continue;
            }
            int left = stack.count() - 1;
            blockMenu.set(slot, left <= 0 ? LogicalItemStack.EMPTY : stack.withCount(left));
            burnRemaining = burnTicksPerFuel;
            fuelsBurned++;
            return true;
        }
        return false;
    }

    private boolean isAccepted(LogicalItemStack stack) {
        Optional<SlimefunItemId> sf = stack.slimefunId();
        if (sf.isPresent() && acceptedFuelKeys.contains(sf.get().toString())) {
            return true;
        }
        return stack.vanillaItemId().filter(acceptedFuelKeys::contains).isPresent();
    }
}
