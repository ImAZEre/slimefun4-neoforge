package io.github.imazere.slimefun.api.inventory;

/**
 * Role of a slot in a {@link BlockMenuPreset}.
 */
public enum MenuSlotRole {
    /** Accepts inserts from players / pipes. */
    INPUT,
    /** Machine output; typically extract-only for automation. */
    OUTPUT,
    /** Both insert and extract. */
    BOTH,
    /** UI-only / locked decorative slot. */
    DECORATION,
    /**
     * Click-locked status display. {@code BlockMenu#set} is allowed so machines can write icons;
     * players and pipes cannot insert or extract.
     */
    STATUS
}
