package io.github.imazere.slimefun.bridge.inventory;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.inventory.MachineMenuHook;
import io.github.imazere.slimefun.api.inventory.MenuSlotRole;
import io.github.imazere.slimefun.api.inventory.MenuSlotSpec;

/**
 * Chest-sized machine menu that enforces {@link MenuSlotSpec} roles for player clicks and shift
 * moves (deep inventory ↔ BE UX beyond a raw {@link ChestMenu}).
 */
public final class MachineChestMenu extends ChestMenu {
    private final MachineInventory machineInventory;
    private final int machineSlots;
    private final Runnable onClose;
    private final Predicate<ItemStack> insertFilter;

    public MachineChestMenu(
            MenuType<ChestMenu> type,
            int containerId,
            Inventory playerInventory,
            MachineInventory machineInventory,
            int rows) {
        this(type, containerId, playerInventory, machineInventory, rows, null, null);
    }

    public MachineChestMenu(
            MenuType<ChestMenu> type,
            int containerId,
            Inventory playerInventory,
            MachineInventory machineInventory,
            int rows,
            Runnable onClose) {
        this(type, containerId, playerInventory, machineInventory, rows, onClose, null);
    }

    public MachineChestMenu(
            MenuType<ChestMenu> type,
            int containerId,
            Inventory playerInventory,
            MachineInventory machineInventory,
            int rows,
            Runnable onClose,
            Predicate<ItemStack> insertFilter) {
        super(type, containerId, playerInventory, machineInventory.container(), rows);
        this.machineInventory = Objects.requireNonNull(machineInventory, "machineInventory");
        this.machineSlots = rows * 9;
        this.onClose = onClose;
        this.insertFilter = insertFilter;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (onClose != null) {
            onClose.run();
        }
    }

    public MachineInventory machineInventory() {
        return machineInventory;
    }

    @Override
    public void clicked(int slotId, int button, ContainerInput containerInput, Player player) {
        if (insertFilter != null
                && slotId >= 0
                && slotId < machineSlots
                && containerInput == ContainerInput.SWAP) {
            ItemStack swapStack = ItemStack.EMPTY;
            if (button >= 0 && button < 9) {
                swapStack = player.getInventory().getItem(button);
            } else if (button == 40) {
                swapStack = player.getOffhandItem();
            }
            if (!swapStack.isEmpty() && !allowsMachineInsert(swapStack)) {
                return;
            }
        }
        if (slotId >= 0 && slotId < machineSlots) {
            MenuSlotSpec spec = machineInventory.menu().preset().slot(slotId).orElse(null);
            if (spec == null || spec.isClickLocked()) {
                return;
            }
            if (spec.role() == MenuSlotRole.OUTPUT
                    && tryHookOutput(slotId, player.isShiftKeyDown())) {
                return;
            }
            ItemStack carried = getCarried();
            Slot slot = getSlot(slotId);
            if (!carried.isEmpty() && spec.allowsInsert() && !allowsMachineInsert(carried)) {
                return;
            }
            if (!carried.isEmpty() && !spec.allowsInsert()) {
                // May still pick up / swap-extract from OUTPUT.
                if (spec.allowsExtract() && !slot.getItem().isEmpty() && carried.isEmpty()) {
                    super.clicked(slotId, button, containerInput, player);
                    syncLogical();
                    notifySlotsChanged();
                }
                return;
            }
        }
        super.clicked(slotId, button, containerInput, player);
        syncLogical();
        notifySlotsChanged();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = getSlot(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        if (index < machineSlots) {
            MenuSlotSpec spec = machineInventory.menu().preset().slot(index).orElse(null);
            if (spec == null || spec.isClickLocked()) {
                return ItemStack.EMPTY;
            }
            // Players may shift-extract from OUTPUT/BOTH; INPUT stays for manual take via click.
            if (spec.role() == MenuSlotRole.INPUT) {
                return ItemStack.EMPTY;
            }
            if (!spec.allowsExtract()) {
                return ItemStack.EMPTY;
            }
            if (spec.role() == MenuSlotRole.OUTPUT && tryHookOutput(index, true)) {
                return ItemStack.EMPTY;
            }
            ItemStack result = super.quickMoveStack(player, index);
            syncLogical();
            notifySlotsChanged();
            return result;
        }
        // From player inventory into machine: only INPUT/BOTH slots.
        ItemStack moving = slot.getItem().copy();
        if (!allowsMachineInsert(moving)) {
            return ItemStack.EMPTY;
        }
        for (int i = 0; i < machineSlots; i++) {
            MenuSlotSpec spec = machineInventory.menu().preset().slot(i).orElse(null);
            if (spec == null || !spec.allowsInsert()) {
                continue;
            }
            Slot target = getSlot(i);
            if (!target.mayPlace(moving)) {
                continue;
            }
            ItemStack result = super.quickMoveStack(player, index);
            syncLogical();
            notifySlotsChanged();
            return result;
        }
        return ItemStack.EMPTY;
    }

    private boolean allowsMachineInsert(ItemStack stack) {
        return insertFilter == null || insertFilter.test(stack);
    }

    private void syncLogical() {
        machineInventory.pullFromContainer();
    }

    private boolean tryHookOutput(int slotId, boolean shiftClick) {
        Optional<MachineMenuHook> hook = lookupHook();
        if (hook.isEmpty()) {
            return false;
        }
        machineInventory.pullFromContainer();
        boolean handled = hook.get().onOutputActivated(machineInventory.menu(), slotId, shiftClick);
        if (handled) {
            machineInventory.pushToContainer();
            notifySlotsChanged();
        }
        return handled;
    }

    private void notifySlotsChanged() {
        lookupHook().ifPresent(hook -> {
            machineInventory.pullFromContainer();
            hook.onSlotsChanged(machineInventory.menu());
            machineInventory.pushToContainer();
        });
    }

    private Optional<MachineMenuHook> lookupHook() {
        if (!Slimefun.isLoaded()) {
            return Optional.empty();
        }
        return Slimefun.api().menus().hook(machineInventory.menu().preset().itemId());
    }
}
