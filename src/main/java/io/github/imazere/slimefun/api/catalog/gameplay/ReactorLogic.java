package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.Map;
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
 * Nuclear / nether-star reactor: requires both fuel and coolant cells to produce energy.
 */
public final class ReactorLogic implements TickingMachine {
    private final String name;
    private final EnergyNode energy;
    private final long energyPerTick;
    private final int burnTicks;
    private final Set<String> fuels;
    private final Set<String> coolants;
    private final Map<String, SlimefunItemId> fuelByproducts;
    private final Supplier<Optional<BlockMenu>> menu;
    private int burnRemaining;
    private int fuelsBurned;
    private int ticks;
    private SlimefunItemId pendingByproduct;

    public ReactorLogic(
            String name,
            EnergyNode energy,
            long energyPerTick,
            int burnTicks,
            Set<String> fuels,
            Set<String> coolants,
            Map<String, SlimefunItemId> fuelByproducts,
            Supplier<Optional<BlockMenu>> menu) {
        this.name = Objects.requireNonNull(name, "name");
        this.energy = Objects.requireNonNull(energy, "energy");
        this.energyPerTick = energyPerTick;
        this.burnTicks = Math.max(1, burnTicks);
        this.fuels = Set.copyOf(Objects.requireNonNull(fuels, "fuels"));
        this.coolants = Set.copyOf(Objects.requireNonNull(coolants, "coolants"));
        this.fuelByproducts = Map.copyOf(Objects.requireNonNull(fuelByproducts, "fuelByproducts"));
        this.menu = Objects.requireNonNull(menu, "menu");
    }

    public String name() {
        return name;
    }

    public int fuelsBurned() {
        return fuelsBurned;
    }

    public int ticks() {
        return ticks;
    }

    @Override
    public int tick() {
        if (burnRemaining <= 0 && !tryIgnite()) {
            return 0;
        }
        energy.insert(energyPerTick);
        burnRemaining--;
        ticks++;
        if (burnRemaining == 0) {
            emitPendingByproduct();
        }
        return 1;
    }

    private void emitPendingByproduct() {
        if (pendingByproduct == null) {
            return;
        }
        Optional<BlockMenu> live = menu.get();
        if (live.isEmpty()) {
            pendingByproduct = null;
            return;
        }
        MenuProcessing.insertOutput(live.get(), LogicalItemStack.ofSlimefun(pendingByproduct, 1));
        pendingByproduct = null;
    }

    private boolean tryIgnite() {
        Optional<BlockMenu> live = menu.get();
        if (live.isEmpty()) {
            return false;
        }
        BlockMenu blockMenu = live.get();
        FuelSlot fuelSlot = findFuelSlot(blockMenu);
        Integer coolantSlot = findSlot(blockMenu, coolants);
        if (fuelSlot == null || coolantSlot == null) {
            return false;
        }
        shrink(blockMenu, fuelSlot.slot());
        shrink(blockMenu, coolantSlot);
        pendingByproduct = fuelByproducts.get(fuelSlot.fuelKey());
        burnRemaining = burnTicks;
        fuelsBurned++;
        return true;
    }

    private record FuelSlot(int slot, String fuelKey) {}

    private FuelSlot findFuelSlot(BlockMenu menu) {
        for (int slot = 0; slot < menu.size(); slot++) {
            var spec = menu.preset().slot(slot);
            if (spec.isEmpty()) {
                continue;
            }
            MenuSlotRole role = spec.get().role();
            if (role != MenuSlotRole.INPUT && role != MenuSlotRole.BOTH) {
                continue;
            }
            LogicalItemStack stack = menu.get(slot);
            if (stack.isEmpty()) {
                continue;
            }
            Optional<SlimefunItemId> sf = stack.slimefunId();
            if (sf.isPresent() && fuels.contains(sf.get().toString())) {
                return new FuelSlot(slot, sf.get().toString());
            }
            Optional<String> vanilla = stack.vanillaItemId();
            if (vanilla.isPresent() && fuels.contains(vanilla.get())) {
                return new FuelSlot(slot, vanilla.get());
            }
        }
        return null;
    }

    private static Integer findSlot(BlockMenu menu, Set<String> keys) {
        for (int slot = 0; slot < menu.size(); slot++) {
            var spec = menu.preset().slot(slot);
            if (spec.isEmpty()) {
                continue;
            }
            MenuSlotRole role = spec.get().role();
            if (role != MenuSlotRole.INPUT && role != MenuSlotRole.BOTH) {
                continue;
            }
            LogicalItemStack stack = menu.get(slot);
            if (stack.isEmpty() || !matches(stack, keys)) {
                continue;
            }
            return slot;
        }
        return null;
    }

    private static void shrink(BlockMenu menu, int slot) {
        LogicalItemStack stack = menu.get(slot);
        int left = stack.count() - 1;
        menu.set(slot, left <= 0 ? LogicalItemStack.EMPTY : stack.withCount(left));
    }

    private static boolean matches(LogicalItemStack stack, Set<String> keys) {
        Optional<SlimefunItemId> sf = stack.slimefunId();
        if (sf.isPresent() && keys.contains(sf.get().toString())) {
            return true;
        }
        return stack.vanillaItemId().filter(keys::contains).isPresent();
    }
}