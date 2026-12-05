package io.github.imazere.slimefun.bridge.item;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import io.github.imazere.slimefun.api.item.ItemRegistry;
import io.github.imazere.slimefun.api.item.SlimefunItem;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Minimal binder from {@link SlimefunItem} definitions to NeoForge {@link Item}/{@link Block}
 * deferred registration.
 *
 * <p>Only IDs whose namespace matches the deferred registers' namespace can be bound. Call during
 * mod construction (before {@code RegisterEvent}).
 */
public final class MinecraftItemBridge {
    private final String namespace;
    private final DeferredRegister.Items items;
    private final DeferredRegister.Blocks blocks;
    private final Map<SlimefunItemId, MinecraftItemBinding> bindings = new LinkedHashMap<>();

    public MinecraftItemBridge(
            String namespace, DeferredRegister.Items items, DeferredRegister.Blocks blocks) {
        this.namespace = Objects.requireNonNull(namespace, "namespace");
        this.items = Objects.requireNonNull(items, "items");
        this.blocks = Objects.requireNonNull(blocks, "blocks");
    }

    public String namespace() {
        return namespace;
    }

    /**
     * Registers {@code item} into the Slimefun registry and binds a NeoForge item (no block).
     */
    public MinecraftItemBinding registerBoundItem(ItemRegistry registry, SlimefunItem item) {
        Objects.requireNonNull(registry, "registry").register(item);
        return bindItem(item);
    }

    /**
     * Registers {@code item} into the Slimefun registry and binds a NeoForge block + block item.
     */
    public MinecraftItemBinding registerBoundBlock(ItemRegistry registry, SlimefunItem item) {
        Objects.requireNonNull(registry, "registry").register(item);
        return bindBlock(item);
    }

    /**
     * Binds an already-registered Slimefun item to a NeoForge {@link Item} only.
     */
    public synchronized MinecraftItemBinding bindItem(SlimefunItem item) {
        SlimefunItemId id = requireBindable(item);
        ensureUnbound(id);
        DeferredItem<Item> deferred = items.registerSimpleItem(id.path());
        MinecraftItemBinding binding = MinecraftItemBinding.itemOnly(id, deferred);
        bindings.put(id, binding);
        return binding;
    }

    /**
     * Binds an already-registered Slimefun item to a NeoForge {@link Block} and matching
     * {@link BlockItem}.
     */
    public synchronized MinecraftItemBinding bindBlock(SlimefunItem item) {
        SlimefunItemId id = requireBindable(item);
        ensureUnbound(id);
        DeferredBlock<Block> deferredBlock = blocks.registerSimpleBlock(id.path());
        DeferredItem<BlockItem> deferredItem = items.registerSimpleBlockItem(deferredBlock);
        MinecraftItemBinding binding = MinecraftItemBinding.blockAndItem(id, deferredBlock, deferredItem);
        bindings.put(id, binding);
        return binding;
    }

    public synchronized Optional<MinecraftItemBinding> get(SlimefunItemId id) {
        return Optional.ofNullable(bindings.get(Objects.requireNonNull(id, "id")));
    }

    public synchronized boolean isBound(SlimefunItemId id) {
        return bindings.containsKey(Objects.requireNonNull(id, "id"));
    }

    public synchronized Collection<MinecraftItemBinding> all() {
        return Collections.unmodifiableCollection(bindings.values());
    }

    public synchronized int size() {
        return bindings.size();
    }

    private SlimefunItemId requireBindable(SlimefunItem item) {
        Objects.requireNonNull(item, "item");
        SlimefunItemId id = item.getId();
        if (!namespace.equals(id.namespace())) {
            throw new IllegalArgumentException(
                    "Cannot bind id " + id + " to deferred registers for namespace '" + namespace + "'");
        }
        return id;
    }

    private void ensureUnbound(SlimefunItemId id) {
        if (bindings.containsKey(id)) {
            throw new IllegalStateException("Already bound to Minecraft registries: " + id);
        }
    }
}
