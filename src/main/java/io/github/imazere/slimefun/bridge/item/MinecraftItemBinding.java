package io.github.imazere.slimefun.bridge.item;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Binding between a {@link SlimefunItemId} and NeoForge registry holders.
 */
public final class MinecraftItemBinding {
    private final SlimefunItemId id;
    private final DeferredItem<? extends Item> item;
    private final DeferredBlock<? extends Block> block;

    private MinecraftItemBinding(
            SlimefunItemId id,
            DeferredItem<? extends Item> item,
            DeferredBlock<? extends Block> block) {
        this.id = Objects.requireNonNull(id, "id");
        this.item = Objects.requireNonNull(item, "item");
        this.block = block;
    }

    public static MinecraftItemBinding itemOnly(SlimefunItemId id, DeferredItem<? extends Item> item) {
        return new MinecraftItemBinding(id, item, null);
    }

    public static MinecraftItemBinding blockAndItem(
            SlimefunItemId id, DeferredBlock<? extends Block> block, DeferredItem<? extends Item> item) {
        return new MinecraftItemBinding(id, item, Objects.requireNonNull(block, "block"));
    }

    public SlimefunItemId id() {
        return id;
    }

    public DeferredItem<? extends Item> item() {
        return item;
    }

    public Optional<DeferredBlock<? extends Block>> block() {
        return Optional.ofNullable(block);
    }

    public Supplier<? extends Item> itemSupplier() {
        return item;
    }

    public boolean hasBlock() {
        return block != null;
    }
}
