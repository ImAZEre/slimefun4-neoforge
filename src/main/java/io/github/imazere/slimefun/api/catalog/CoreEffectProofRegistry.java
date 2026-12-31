package io.github.imazere.slimefun.api.catalog;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.catalog.gameplay.BackpackSpec;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Item ids with in-world effect proof via NeoForge gameplay bridges (not bind-only / menu stubs).
 * Used by {@link CoreItemFidelity} independent scoring — aligned with addon-100 cleanup brief.
 */
public final class CoreEffectProofRegistry {
    private CoreEffectProofRegistry() {}

    public static Set<SlimefunItemId> effectProofIds(SlimefunApi api) {
        Set<SlimefunItemId> ids = new HashSet<>();
        api.foods().all().forEach(f -> ids.add(f.itemId()));
        for (String path : BRIDGE_PROOF_PATHS) {
            ids.add(SlimefunItemId.parse("slimefun:" + path));
        }
        for (var spec : BackpackSpec.all().values()) {
            ids.add(spec.id());
        }
        ids.add(SlimefunItemId.parse("slimefun:ender_backpack"));
        return ids;
    }

  /** Paths handled by substantive {@code *GameEvents} bridges (heal, craft, flight, rituals, etc.). */
    private static final List<String> BRIDGE_PROOF_PATHS = List.of(
            "rag",
            "bandage",
            "splint",
            "vitamins",
            "medicine",
            "flask_of_knowledge",
            "filled_flask_of_knowledge",
            "infernal_bonemeal",
            "magical_zombie_pills",
            "scroll_of_dimensional_teleposition",
            "gold_pan",
            "nether_gold_pan",
            "explosive_pickaxe",
            "explosive_shovel",
            "explosive_bow",
            "icy_bow",
            "smelters_pickaxe",
            "grappling_hook",
            "lumber_axe",
            "pickaxe_of_containment",
            "tape_measure",
            "organic_food",
            "organic_food_wheat",
            "organic_food_carrot",
            "organic_food_potato",
            "organic_food_seeds",
            "organic_food_beetroot",
            "organic_food_melon",
            "organic_food_apple",
            "organic_food_sweet_berries",
            "organic_food_kelp",
            "organic_food_cocoa",
            "organic_food_seagrass",
            "fertilizer",
            "fertilizer_wheat",
            "fertilizer_carrot",
            "fertilizer_potato",
            "fertilizer_seeds",
            "fertilizer_beetroot",
            "fertilizer_melon",
            "fertilizer_apple",
            "fertilizer_sweet_berries",
            "fertilizer_kelp",
            "fertilizer_cocoa",
            "fertilizer_seagrass",
            "portable_geo_scanner",
            "gps_geo_scanner",
            "energy_regulator");
}