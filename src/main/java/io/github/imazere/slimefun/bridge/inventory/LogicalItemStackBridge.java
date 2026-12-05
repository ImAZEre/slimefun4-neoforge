package io.github.imazere.slimefun.bridge.inventory;

import java.util.Objects;
import java.util.Optional;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.bridge.item.MinecraftItemBinding;
import io.github.imazere.slimefun.bridge.item.MinecraftItemBridge;

/**
 * Converts between {@link LogicalItemStack} and Minecraft {@link ItemStack}.
 */
public final class LogicalItemStackBridge {
    private LogicalItemStackBridge() {}

    public static ItemStack toItemStack(LogicalItemStack logical) {
        Objects.requireNonNull(logical, "logical");
        if (logical.isEmpty()) {
            return ItemStack.EMPTY;
        }

        Optional<Item> fromBinding = logical.slimefunId().flatMap(LogicalItemStackBridge::itemFromBinding);
        if (fromBinding.isPresent()) {
            return new ItemStack(fromBinding.get(), logical.count());
        }

        Optional<String> vanilla = logical.vanillaItemId();
        if (vanilla.isPresent()) {
            Item item = BuiltInRegistries.ITEM.getValue(Identifier.parse(vanilla.get()));
            if (item != null && item != Items.AIR) {
                return new ItemStack(item, logical.count());
            }
        }

        // Slimefun-only stack with no Minecraft bind yet — cannot materialize.
        return ItemStack.EMPTY;
    }

    public static LogicalItemStack fromItemStack(ItemStack stack) {
        Objects.requireNonNull(stack, "stack");
        if (stack.isEmpty()) {
            return LogicalItemStack.EMPTY;
        }
        Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        String vanilla = id.toString();

        Optional<SlimefunItemId> slimefunId = findSlimefunId(stack.getItem());
        if (slimefunId.isPresent()) {
            return LogicalItemStack.of(slimefunId.get(), vanilla, stack.getCount());
        }
        return LogicalItemStack.ofVanilla(vanilla, stack.getCount());
    }

    private static Optional<Item> itemFromBinding(SlimefunItemId id) {
        if (!isSlimefunLoaded()) {
            return Optional.empty();
        }
        MinecraftItemBridge bridge = Slimefun.getInstance().itemBridge();
        Optional<MinecraftItemBinding> binding = bridge.get(id);
        if (binding.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(binding.get().item().get());
    }

    private static boolean isSlimefunLoaded() {
        try {
            Slimefun.getInstance();
            return true;
        } catch (IllegalStateException ex) {
            return false;
        }
    }

    private static Optional<SlimefunItemId> findSlimefunId(Item item) {
        if (!isSlimefunLoaded()) {
            return Optional.empty();
        }
        Identifier key = BuiltInRegistries.ITEM.getKey(item);
        SlimefunItemId candidate = new SlimefunItemId(key.getNamespace(), key.getPath());
        if (Slimefun.getInstance().itemBridge().isBound(candidate)) {
            return Optional.of(candidate);
        }
        return Optional.empty();
    }
}
