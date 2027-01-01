package io.github.imazere.slimefun.api.catalog.gameplay;

import io.github.imazere.slimefun.api.event.ItemUseContext;

/** Logical rune activation (NeoForge {@code RuneGameEvents} handles enchant / soulbind / villagers). */
public final class RuneItemEffects {
    private RuneItemEffects() {}

    static boolean onUse(ItemUseContext context) {
        String path = context.itemId().path();
        if (!path.startsWith("ancient_rune_") && !"blank_rune".equals(path)) {
            return false;
        }
        // Upstream blank and elemental runes have no item use; ritual runes use toss / entity interact.
        return false;
    }

    public static boolean runeTouchedBlock(java.util.UUID playerId) {
        return false;
    }

    public static String lastBuff(java.util.UUID playerId) {
        return null;
    }

    public static void clearBuffsForTests() {}
}