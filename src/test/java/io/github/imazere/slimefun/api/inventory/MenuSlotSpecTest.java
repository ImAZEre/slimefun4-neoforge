package io.github.imazere.slimefun.api.inventory;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MenuSlotSpecTest {
    @Test
    void statusIsClickLockedNotExtractable() {
        MenuSlotSpec spec = new MenuSlotSpec(0, MenuSlotRole.STATUS);
        assertTrue(spec.isClickLocked());
        assertFalse(spec.allowsExtract());
        assertFalse(spec.allowsInsert());
        assertFalse(spec.isDecoration());
    }

    @Test
    void decorationIsClickLocked() {
        MenuSlotSpec spec = new MenuSlotSpec(13, MenuSlotRole.DECORATION);
        assertTrue(spec.isClickLocked());
        assertTrue(spec.isDecoration());
        assertFalse(spec.allowsExtract());
    }
}
