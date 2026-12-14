package io.github.imazere.slimefun.api.inventory;

import java.util.Objects;

/**
 * One slot in a {@link BlockMenuPreset}.
 */
public final class MenuSlotSpec {
    private final int index;
    private final MenuSlotRole role;

    public MenuSlotSpec(int index, MenuSlotRole role) {
        if (index < 0) {
            throw new IllegalArgumentException("index must be >= 0");
        }
        this.index = index;
        this.role = Objects.requireNonNull(role, "role");
    }

    public int index() {
        return index;
    }

    public MenuSlotRole role() {
        return role;
    }

    public boolean allowsInsert() {
        return role == MenuSlotRole.INPUT || role == MenuSlotRole.BOTH;
    }

    public boolean allowsExtract() {
        return role == MenuSlotRole.OUTPUT || role == MenuSlotRole.BOTH;
    }

    public boolean isDecoration() {
        return role == MenuSlotRole.DECORATION;
    }

    /** True when player clicks and shift-moves must not touch this slot. */
    public boolean isClickLocked() {
        return role == MenuSlotRole.DECORATION || role == MenuSlotRole.STATUS;
    }
}
