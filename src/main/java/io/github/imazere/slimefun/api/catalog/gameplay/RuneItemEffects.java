package io.github.imazere.slimefun.api.catalog.gameplay;

import io.github.imazere.slimefun.api.event.ItemUseContext;

/** Logical rune activation (NeoForge bridge may add particles / XP). */
public final class RuneItemEffects {
    private RuneItemEffects() {}

    static boolean onUse(ItemUseContext context) {
        // Claim use so bound listeners count; bridge applies visuals.
        return context.itemId().path().startsWith("ancient_rune_") || "blank_rune".equals(context.itemId().path());
    }
}