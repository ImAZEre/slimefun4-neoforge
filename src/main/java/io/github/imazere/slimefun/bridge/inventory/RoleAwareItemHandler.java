package io.github.imazere.slimefun.bridge.inventory;

import java.util.Objects;

import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.TransferPreconditions;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.inventory.MenuSlotSpec;

/**
 * {@link ResourceHandler} over a {@link MachineInventory} that respects {@link MenuSlotSpec} insert /
 * extract roles for automation (pipes / hoppers via Item.BLOCK).
 */
public final class RoleAwareItemHandler implements ResourceHandler<ItemResource> {
    private final MachineInventory inventory;
    private final ResourceHandler<ItemResource> delegate;

    public RoleAwareItemHandler(MachineInventory inventory) {
        this.inventory = Objects.requireNonNull(inventory, "inventory");
        this.delegate = inventory.asHandler();
    }

    public MachineInventory inventory() {
        return inventory;
    }

    @Override
    public int size() {
        return delegate.size();
    }

    @Override
    public ItemResource getResource(int index) {
        return delegate.getResource(index);
    }

    @Override
    public long getAmountAsLong(int index) {
        return delegate.getAmountAsLong(index);
    }

    @Override
    public long getCapacityAsLong(int index, ItemResource resource) {
        if (!allowsInsert(index) && !resource.isEmpty()) {
            // Capacity 0 for inserts into extract-only / decoration slots.
            MenuSlotSpec spec = spec(index);
            if (spec != null && !spec.allowsInsert()) {
                return 0L;
            }
        }
        return delegate.getCapacityAsLong(index, resource);
    }

    @Override
    public boolean isValid(int index, ItemResource resource) {
        TransferPreconditions.checkNonEmpty(resource);
        return allowsInsert(index) && delegate.isValid(index, resource);
    }

    @Override
    public int insert(int index, ItemResource resource, int amount, TransactionContext transaction) {
        if (!allowsInsert(index)) {
            return 0;
        }
        return delegate.insert(index, resource, amount, transaction);
    }

    @Override
    public int extract(int index, ItemResource resource, int amount, TransactionContext transaction) {
        if (!allowsExtract(index)) {
            return 0;
        }
        return delegate.extract(index, resource, amount, transaction);
    }

    private boolean allowsInsert(int index) {
        MenuSlotSpec spec = spec(index);
        return spec != null && spec.allowsInsert();
    }

    private boolean allowsExtract(int index) {
        MenuSlotSpec spec = spec(index);
        return spec != null && spec.allowsExtract();
    }

    private MenuSlotSpec spec(int index) {
        BlockMenu menu = inventory.menu();
        if (index < 0 || index >= menu.size()) {
            return null;
        }
        return menu.preset().slot(index).orElse(null);
    }
}
