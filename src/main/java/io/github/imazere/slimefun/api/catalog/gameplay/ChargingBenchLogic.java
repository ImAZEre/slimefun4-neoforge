package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import io.github.imazere.slimefun.api.energy.EnergyNode;
import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.inventory.MenuSlotRole;
import io.github.imazere.slimefun.api.item.ItemCharge;
import io.github.imazere.slimefun.api.item.RechargeableItems;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.tick.TickingMachine;

/**
 * Charges rechargeable items in INPUT slots (upstream {@code ChargingBench}).
 *
 * <p>Consumes {@code energyPerTick} FE-equivalent and inserts {@code energyPerTick / 2} charge
 * units. Fully charged (or non-rechargeable) stacks are pushed to OUTPUT.
 */
public final class ChargingBenchLogic implements TickingMachine {
    private final String name;
    private final EnergyNode energy;
    private final long energyPerTick;
    private final Supplier<Optional<BlockMenu>> menu;
    private int chargedTicks;
    private int ejected;

    public ChargingBenchLogic(
            String name, EnergyNode energy, long energyPerTick, Supplier<Optional<BlockMenu>> menu) {
        this.name = Objects.requireNonNull(name, "name");
        this.energy = Objects.requireNonNull(energy, "energy");
        this.energyPerTick = energyPerTick;
        this.menu = Objects.requireNonNull(menu, "menu");
    }

    public String name() {
        return name;
    }

    public int chargedTicks() {
        return chargedTicks;
    }

    public int ejected() {
        return ejected;
    }

    @Override
    public int tick() {
        if (energy.extract(energyPerTick) < energyPerTick) {
            return 0;
        }
        Optional<BlockMenu> live = menu.get();
        if (live.isEmpty()) {
            return 0;
        }
        BlockMenu blockMenu = live.get();
        float chargePerTick = energyPerTick / 2f;
        for (int slot = 0; slot < blockMenu.size(); slot++) {
            MenuSlotRole role = blockMenu.preset().slot(slot).orElseThrow().role();
            if (role != MenuSlotRole.INPUT && role != MenuSlotRole.BOTH) {
                continue;
            }
            LogicalItemStack stack = blockMenu.get(slot);
            if (stack.isEmpty() || stack.count() != 1) {
                continue;
            }
            Optional<SlimefunItemId> id = stack.slimefunId();
            if (id.isEmpty() || !RechargeableItems.isRechargeable(id.get())) {
                if (ejectToOutput(blockMenu, slot, stack)) {
                    ejected++;
                    return 1;
                }
                continue;
            }
            float capacity = (float) RechargeableItems.capacity(id.get()).orElseThrow();
            float stored = stack.itemCharge().isPresent()
                    ? (float) stack.itemCharge().getAsDouble()
                    : 0f;
            ItemCharge charge = new ItemCharge(capacity, Math.min(capacity, Math.max(0f, stored)));
            float inserted = charge.insert(chargePerTick);
            if (inserted > 0f) {
                blockMenu.set(slot, stack.withCharge(charge.stored()));
                chargedTicks++;
                return 1;
            }
            if (ejectToOutput(blockMenu, slot, stack.withCharge(charge.stored()))) {
                ejected++;
            }
            return 1;
        }
        return 0;
    }

    private static boolean ejectToOutput(BlockMenu menu, int slot, LogicalItemStack stack) {
        if (MenuProcessing.insertOutput(menu, stack) != 0) {
            return false;
        }
        menu.clear(slot);
        return true;
    }
}
