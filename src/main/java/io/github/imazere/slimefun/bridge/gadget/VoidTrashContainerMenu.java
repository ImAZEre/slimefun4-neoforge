package io.github.imazere.slimefun.bridge.gadget;

import net.minecraft.network.chat.Component;
import net.minecraft.util.Prediction;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

/** Chest menu that voids all contents when closed (portable dustbin). */
public final class VoidTrashContainerMenu extends ChestMenu {
    private final Runnable onClose;

    public VoidTrashContainerMenu(int containerId, Inventory playerInventory, SimpleContainer trash, Runnable onClose) {
        super(MenuType.GENERIC_9x3, containerId, playerInventory, trash, 3);
        this.onClose = onClose;
    }

    @Override
    public void removed(Player player) {
        for (int i = 0; i < getContainer().getContainerSize(); i++) {
            ItemStack stack = getContainer().getItem(i);
            if (stack == null || stack.isEmpty()) {
                continue;
            }
            if (!player.getInventory().add(stack.copy())) {
                player.drop(stack.copy(), false, Prediction.PREDICTED);
            }
            getContainer().setItem(i, ItemStack.EMPTY);
        }
        onClose.run();
        super.removed(player);
    }
}