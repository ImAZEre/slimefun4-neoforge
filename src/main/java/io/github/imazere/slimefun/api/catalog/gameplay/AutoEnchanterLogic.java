package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import io.github.imazere.slimefun.api.energy.EnergyNode;
import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.inventory.MenuSlotRole;
import io.github.imazere.slimefun.api.tick.TickingMachine;

/**
 * Auto-enchanter: drains energy and, each cycle, applies an enchanted book onto gear in INPUT
 * via {@link EnchantTransfer} (logical or NeoForge ItemStack enchant bridge).
 */
public final class AutoEnchanterLogic implements TickingMachine {
    @FunctionalInterface
    public interface EnchantTransfer {
        /** @return {@code true} when a book was applied / consumed */
        boolean transfer(BlockMenu menu);
    }

    private final String name;
    private final EnergyNode energy;
    private final long energyPerTick;
    private final int ticksPerCycle;
    private final Supplier<Optional<BlockMenu>> menu;
    private final EnchantTransfer transfer;
    private int progress;
    private int applied;

    public AutoEnchanterLogic(
            String name,
            EnergyNode energy,
            long energyPerTick,
            int ticksPerCycle,
            Supplier<Optional<BlockMenu>> menu,
            EnchantTransfer transfer) {
        this.name = Objects.requireNonNull(name, "name");
        this.energy = Objects.requireNonNull(energy, "energy");
        this.energyPerTick = energyPerTick;
        this.ticksPerCycle = Math.max(1, ticksPerCycle);
        this.menu = Objects.requireNonNull(menu, "menu");
        this.transfer = Objects.requireNonNull(transfer, "transfer");
    }

    public String name() {
        return name;
    }

    public int applied() {
        return applied;
    }

    /** Logical fallback: consume vanilla enchanted_book + move any other INPUT to OUTPUT. */
    public static boolean logicalTransfer(BlockMenu menu) {
        Objects.requireNonNull(menu, "menu");
        Integer bookSlot = null;
        Integer gearSlot = null;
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
            if (stack.vanillaItemId().filter("minecraft:enchanted_book"::equals).isPresent()) {
                bookSlot = slot;
            } else if (gearSlot == null) {
                gearSlot = slot;
            }
        }
        if (bookSlot == null || gearSlot == null) {
            return false;
        }
        LogicalItemStack gear = menu.get(gearSlot);
        menu.set(bookSlot, LogicalItemStack.EMPTY);
        menu.set(gearSlot, LogicalItemStack.EMPTY);
        return MenuProcessing.insertOutput(menu, gear) == 0;
    }

    /**
     * Disenchanter path: strip INPUT gear to plain item and emit vanilla enchanted_book placeholder.
     */
    public static boolean disenchantTransfer(BlockMenu menu) {
        Objects.requireNonNull(menu, "menu");
        Integer gearSlot = null;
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
            if (!stack.isEmpty() && stack.slimefunId().isPresent()) {
                gearSlot = slot;
                break;
            }
            if (!stack.isEmpty() && gearSlot == null) {
                gearSlot = slot;
            }
        }
        if (gearSlot == null) {
            return false;
        }
        LogicalItemStack gear = menu.get(gearSlot);
        menu.set(gearSlot, LogicalItemStack.EMPTY);
        if (MenuProcessing.insertOutput(menu, gear) != 0) {
            menu.set(gearSlot, gear);
            return false;
        }
        LogicalItemStack book = LogicalItemStack.ofVanilla("minecraft:enchanted_book", 1);
        return MenuProcessing.insertOutput(menu, book) == 0;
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
        if (transfer.transfer(live.get())) {
            applied++;
        }
        return 1;
    }
}
