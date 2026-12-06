package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Registers item-use / tool-damage listeners for high-traffic core tools.
 *
 * <p>Behaviour is intentionally light (loggable no-op success) — full gold-pan loot tables and
 * explosive blast radii remain later fidelity work.
 */
public final class CoreToolListeners {
    private final List<SlimefunItemId> toolIds = new ArrayList<>();

    public List<SlimefunItemId> toolIds() {
        return Collections.unmodifiableList(toolIds);
    }

    public static CoreToolListeners register(SlimefunApi api) {
        CoreToolListeners pack = new CoreToolListeners();
        for (String path : TOOLS) {
            SlimefunItemId id = SlimefunItemId.parse("slimefun:" + path);
            api.listeners()
                    .onItemUse(id, context -> true);
            api.combat().onToolDamage(id, (ctx, amount) -> amount);
            pack.toolIds.add(id);
        }
        return pack;
    }

    private static final List<String> TOOLS = List.of(
            "gold_pan",
            "nether_gold_pan",
            "explosive_pickaxe",
            "explosive_shovel",
            "explosive_bow",
            "smelters_pickaxe",
            "climbing_pick",
            "lumber_axe",
            "grappling_hook",
            "cargo_motor",
            "gps_marker_tool",
            "portable_geo_scanner",
            "portable_teleporter",
            "portable_crafter",
            "portable_dustbin",
            "multimeter",
            "cooler",
            "reactor_collant_cell",
            "nether_ice_coolant_cell",
            "crafting_motor",
            "infused_magnet",
            "android_memory_core");
}
