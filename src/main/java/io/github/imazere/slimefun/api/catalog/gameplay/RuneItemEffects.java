package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import io.github.imazere.slimefun.api.event.ItemUseContext;
import io.github.imazere.slimefun.api.world.StaticWorldEnvironmentView;

/** Logical rune activation (NeoForge {@code RuneGameEvents} adds mob effects). */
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
        if (context.hasTargetBlock()) {
            StaticWorldEnvironmentView world =
                    SpecialtyToolBindings.playerWorlds().get(context.playerId());
            if (world != null) {
                int x = context.targetX().orElse(0);
                int y = context.targetY().orElse(64);
                int z = context.targetZ().orElse(0);
                String block = world.blockIdAt(x, y, z).orElse("");
                if (block.contains("wheat")) {
                    world.setBlockId(x, y, z, "minecraft:wheat@age=7@rune=" + path);
                } else {
                    world.setBlockId(x, y, z, block + "@rune=" + path);
                }
                return world.blockIdAt(x, y, z).orElse("").contains("@rune=");
            }
        }
        return buff != null || "blank_rune".equals(path);
    }

    public static boolean runeTouchedBlock(java.util.UUID playerId) {
        StaticWorldEnvironmentView world = SpecialtyToolBindings.playerWorlds().get(playerId);
        if (world == null) {
            return false;
        }
        for (int x = 0; x < 32; x++) {
            for (int z = 0; z < 32; z++) {
                for (int y = 60; y < 72; y++) {
                    if (world.blockIdAt(x, y, z).orElse("").contains("@rune=")) {
                        return true;
                    }
                }
            }
        }
        return false;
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