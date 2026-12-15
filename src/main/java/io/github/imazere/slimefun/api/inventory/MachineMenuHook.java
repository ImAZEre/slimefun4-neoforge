package io.github.imazere.slimefun.api.inventory;

/**
 * Addon callback for NeoForge {@code MachineChestMenu} clicks on a registered machine GUI.
 *
 * <p>{@link #onSlotsChanged} runs after any machine-slot mutation. {@link #onOutputActivated}
 * runs when the player clicks or shift-moves an {@link MenuSlotRole#OUTPUT} slot; returning
 * {@code true} consumes the click (preview stacks must not be taken as loot).
 */
public interface MachineMenuHook {
    default void onSlotsChanged(BlockMenu menu) {}

    default boolean onOutputActivated(BlockMenu menu, int slotIndex, boolean shiftClick) {
        return false;
    }
}
