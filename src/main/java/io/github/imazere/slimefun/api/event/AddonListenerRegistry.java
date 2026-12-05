package io.github.imazere.slimefun.api.event;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Registers addon listeners for Slimefun item use, block interact, and block break.
 *
 * <p>Multiple listeners may be registered for the same id; they run in registration order until
 * one returns {@code true} (handled).
 */
public final class AddonListenerRegistry {
    private final Map<SlimefunItemId, List<ItemUseListener>> itemUse = new ConcurrentHashMap<>();
    private final Map<SlimefunItemId, List<BlockInteractListener>> blockInteract =
            new ConcurrentHashMap<>();
    private final Map<SlimefunItemId, List<BlockBreakListener>> toolBreak = new ConcurrentHashMap<>();
    private final Map<SlimefunItemId, List<BlockBreakListener>> slimefunBlockBreak =
            new ConcurrentHashMap<>();

    public void onItemUse(SlimefunItemId itemId, ItemUseListener listener) {
        itemUse.computeIfAbsent(Objects.requireNonNull(itemId, "itemId"), k -> new ArrayList<>())
                .add(Objects.requireNonNull(listener, "listener"));
    }

    public void onBlockInteract(SlimefunItemId blockId, BlockInteractListener listener) {
        blockInteract
                .computeIfAbsent(Objects.requireNonNull(blockId, "blockId"), k -> new ArrayList<>())
                .add(Objects.requireNonNull(listener, "listener"));
    }

    /** Fired when the player breaks any block while holding this Slimefun tool/item. */
    public void onToolBreak(SlimefunItemId toolId, BlockBreakListener listener) {
        toolBreak
                .computeIfAbsent(Objects.requireNonNull(toolId, "toolId"), k -> new ArrayList<>())
                .add(Objects.requireNonNull(listener, "listener"));
    }

    /** Fired when a Slimefun-bound block with this id is broken. */
    public void onSlimefunBlockBreak(SlimefunItemId blockId, BlockBreakListener listener) {
        slimefunBlockBreak
                .computeIfAbsent(Objects.requireNonNull(blockId, "blockId"), k -> new ArrayList<>())
                .add(Objects.requireNonNull(listener, "listener"));
    }

    public boolean dispatchItemUse(ItemUseContext context) {
        Objects.requireNonNull(context, "context");
        return dispatch(itemUse.get(context.itemId()), listener -> listener.onItemUse(context));
    }

    public boolean dispatchBlockInteract(BlockInteractContext context) {
        Objects.requireNonNull(context, "context");
        return dispatch(
                blockInteract.get(context.blockId()), listener -> listener.onBlockInteract(context));
    }

    public boolean dispatchBlockBreak(BlockBreakContext context) {
        Objects.requireNonNull(context, "context");
        if (context.toolSlimefunId().isPresent()
                && dispatch(
                        toolBreak.get(context.toolSlimefunId().get()),
                        listener -> listener.onBlockBreak(context))) {
            return true;
        }
        if (context.brokenSlimefunId().isPresent()) {
            return dispatch(
                    slimefunBlockBreak.get(context.brokenSlimefunId().get()),
                    listener -> listener.onBlockBreak(context));
        }
        return false;
    }

    public int itemUseListenerCount() {
        return itemUse.values().stream().mapToInt(List::size).sum();
    }

    public int blockInteractListenerCount() {
        return blockInteract.values().stream().mapToInt(List::size).sum();
    }

    public int breakListenerCount() {
        return toolBreak.values().stream().mapToInt(List::size).sum()
                + slimefunBlockBreak.values().stream().mapToInt(List::size).sum();
    }

    public Optional<List<ItemUseListener>> itemUseListeners(SlimefunItemId id) {
        return Optional.ofNullable(itemUse.get(Objects.requireNonNull(id, "id")))
                .map(List::copyOf);
    }

    private static <T> boolean dispatch(List<T> listeners, Function<T, Boolean> call) {
        if (listeners == null || listeners.isEmpty()) {
            return false;
        }
        for (T listener : List.copyOf(listeners)) {
            if (Boolean.TRUE.equals(call.apply(listener))) {
                return true;
            }
        }
        return false;
    }
}
