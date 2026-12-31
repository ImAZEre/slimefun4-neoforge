package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import io.github.imazere.slimefun.api.event.ItemUseContext;

/** Logical rune activation (NeoForge bridge may add particles / XP). */
public final class RuneItemEffects {
    private static final Map<UUID, String> LAST_BUFF = new ConcurrentHashMap<>();

    private RuneItemEffects() {}

    static boolean onUse(ItemUseContext context) {
        String path = context.itemId().path();
        if (!path.startsWith("ancient_rune_") && !"blank_rune".equals(path)) {
            return false;
        }
        String buff = buffFor(path);
        if (buff != null) {
            LAST_BUFF.put(context.playerId(), buff);
        }
        return true;
    }

    public static String lastBuff(UUID playerId) {
        return LAST_BUFF.get(playerId);
    }

    public static void clearBuffsForTests() {
        LAST_BUFF.clear();
    }

    private static String buffFor(String path) {
        if (path.contains("fire")) {
            return "minecraft:fire_resistance";
        }
        if (path.contains("water")) {
            return "minecraft:water_breathing";
        }
        if (path.contains("air")) {
            return "minecraft:slow_falling";
        }
        if ("blank_rune".equals(path)) {
            return null;
        }
        return "minecraft:regeneration";
    }
}