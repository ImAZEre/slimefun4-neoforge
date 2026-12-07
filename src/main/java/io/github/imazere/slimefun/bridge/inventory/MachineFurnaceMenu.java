package io.github.imazere.slimefun.bridge.inventory;

import java.util.Objects;
import java.util.function.Supplier;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import io.github.imazere.slimefun.api.catalog.gameplay.FurnaceCookState;

/**
 * Vanilla {@link MenuType#FURNACE}-shaped menu over enhanced-furnace machine inventory slots
 * (10 = ingredient, 11 = fuel, 14 = result) with AbstractFurnace-style cook/burn data slots.
 *
 * <p><b>Why not subclass {@code AbstractFurnaceBlockEntity}?</b> Enhanced furnaces already cook via
 * Slimefun {@code SMELTERY} recipes on {@code MachineBlockEntity}. A full AbstractFurnace BE would
 * duplicate inventory / tick ownership, fight the shared machine menu preset, and still would not
 * unlock a useful vanilla recipe book (vanilla cooking recipes ≠ SMELTERY). Keep this MenuType +
 * {@link FurnaceCookState} bridge instead; recipe-book UI remains intentionally skipped.
 */
public final class MachineFurnaceMenu extends AbstractContainerMenu {
    public static final int SLOT_INGREDIENT = 0;
    public static final int SLOT_FUEL = 1;
    public static final int SLOT_RESULT = 2;

    private static final int LOGICAL_INGREDIENT = 10;
    private static final int LOGICAL_FUEL = 11;
    private static final int LOGICAL_RESULT = 14;

    private final MachineInventory machineInventory;
    private final Supplier<FurnaceCookState> cookState;
    private final ContainerData data;

    public MachineFurnaceMenu(
            int containerId,
            Inventory playerInventory,
            MachineInventory machineInventory,
            Supplier<FurnaceCookState> cookState) {
        super(MenuType.FURNACE, containerId);
        this.machineInventory = Objects.requireNonNull(machineInventory, "machineInventory");
        this.cookState = Objects.requireNonNull(cookState, "cookState");
        this.data = new SimpleContainerData(4);

        addSlot(new MappedSlot(machineInventory, LOGICAL_INGREDIENT, 56, 17, true));
        addSlot(new MappedSlot(machineInventory, LOGICAL_FUEL, 56, 53, true));
        addSlot(new MappedSlot(machineInventory, LOGICAL_RESULT, 116, 35, false));

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInventory, col, 8 + col * 18, 142));
        }

        addDataSlots(data);
        syncCookData();
    }

    public MachineInventory machineInventory() {
        return machineInventory;
    }

    @Override
    public boolean stillValid(Player player) {
        // AbstractFurnace-style: keep menu open while the machine inventory is still bound.
        return machineInventory != null && !player.isSpectator();
    }

    @Override
    public void broadcastChanges() {
        syncCookData();
        super.broadcastChanges();
        machineInventory.pullFromContainer();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = getSlot(index);
        if (!slot.hasItem()) {
            return result;
        }
        ItemStack stack = slot.getItem();
        result = stack.copy();
        if (index == SLOT_RESULT) {
            if (!moveItemStackTo(stack, 3, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
            slot.onQuickCraft(stack, result);
        } else if (index != SLOT_INGREDIENT && index != SLOT_FUEL) {
            if (!moveItemStackTo(stack, SLOT_INGREDIENT, SLOT_FUEL + 1, false)) {
                return ItemStack.EMPTY;
            }
        } else if (!moveItemStackTo(stack, 3, slots.size(), false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        machineInventory.pullFromContainer();
        return result;
    }

    private void syncCookData() {
        FurnaceCookState cook = cookState.get();
        if (cook == null) {
            data.set(0, 0);
            data.set(1, 0);
            data.set(2, 0);
            data.set(3, 0);
            return;
        }
        data.set(0, cook.litTimeRemaining());
        data.set(1, cook.litTotalTime());
        data.set(2, cook.cookingTimer());
        data.set(3, cook.cookingTotalTime());
    }

    private static final class MappedSlot extends Slot {
        private final MachineInventory inventory;
        private final boolean mayPlace;

        MappedSlot(MachineInventory inventory, int logicalSlot, int x, int y, boolean mayPlace) {
            super(inventory.container(), logicalSlot, x, y);
            this.inventory = inventory;
            this.mayPlace = mayPlace;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return mayPlace;
        }

        @Override
        public void setChanged() {
            super.setChanged();
            inventory.pullFromContainer();
        }
    }
}
