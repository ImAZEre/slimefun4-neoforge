package io.github.imazere.slimefun.bridge.inventory;

import java.util.Objects;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.VanillaContainerWrapper;

import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.inventory.BlockMenuPreset;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;

/**
 * Minecraft {@link Container} view over a logical {@link BlockMenu}, kept in sync both ways.
 */
public final class MachineInventory {
    private final BlockMenu menu;
    private final SimpleContainer container;
    private boolean syncing;

    public MachineInventory(BlockMenu menu) {
        this.menu = Objects.requireNonNull(menu, "menu");
        this.container = new SimpleContainer(menu.size()) {
            @Override
            public void setChanged() {
                super.setChanged();
                if (!syncing) {
                    pullFromContainer();
                }
            }
        };
        pushToContainer();
    }

    public static MachineInventory create(BlockMenuPreset preset) {
        return new MachineInventory(new BlockMenu(preset));
    }

    public BlockMenu menu() {
        return menu;
    }

    public SimpleContainer container() {
        return container;
    }

    public void saveItems(ValueOutput output, String key) {
        pullFromContainer();
        container.storeAsItemList(output.list(key, ItemStack.CODEC));
    }

    public void loadItems(ValueInput.TypedInputList<ItemStack> items) {
        container.fromItemList(items);
        pullFromContainer();
    }

    public ResourceHandler<ItemResource> asHandler() {
        return VanillaContainerWrapper.of(container);
    }

    public BlockMenuPreset preset() {
        return menu.preset();
    }

    public void setLogical(int slot, LogicalItemStack stack) {
        syncing = true;
        try {
            menu.set(slot, stack);
            container.setItem(slot, LogicalItemStackBridge.toItemStack(menu.get(slot)));
        } finally {
            syncing = false;
        }
    }

    public void pushToContainer() {
        syncing = true;
        try {
            for (int i = 0; i < menu.size(); i++) {
                container.setItem(i, LogicalItemStackBridge.toItemStack(menu.get(i)));
            }
        } finally {
            syncing = false;
        }
    }

    public void pullFromContainer() {
        syncing = true;
        try {
            for (int i = 0; i < menu.size(); i++) {
                ItemStack stack = container.getItem(i);
                menu.set(i, LogicalItemStackBridge.fromItemStack(stack));
            }
        } finally {
            syncing = false;
        }
    }
}
