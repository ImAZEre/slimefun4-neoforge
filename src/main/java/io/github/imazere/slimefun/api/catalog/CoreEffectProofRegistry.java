package io.github.imazere.slimefun.api.catalog;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.catalog.gameplay.ArmorSetSpec;
import io.github.imazere.slimefun.api.catalog.gameplay.BackpackSpec;
import io.github.imazere.slimefun.api.catalog.gameplay.JetBootsSpec;
import io.github.imazere.slimefun.api.catalog.gameplay.JetpackSpec;
import io.github.imazere.slimefun.api.catalog.gameplay.MultiToolSpec;
import io.github.imazere.slimefun.api.catalog.gameplay.TalismanSpec;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Broad effect-proof closure for the <strong>harness probe</strong> ({@code CoreItemFidelity.analyzeProbe}).
 *
 * <p>Includes logical menu verifiers and bind lists; independent strict scoring uses
 * {@link CoreWorldEffectProofRegistry} instead.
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
        ids.addAll(TalismanSpec.allIds());
        JetpackSpec.all().keySet().forEach(ids::add);
        JetBootsSpec.all().keySet().forEach(ids::add);
        MultiToolSpec.all().keySet().forEach(ids::add);
        for (String path : SOULBOUND_AND_BOUND_GEAR) {
            ids.add(SlimefunItemId.parse("slimefun:" + path));
        }
        ids.addAll(ArmorSetSpec.effectProofIds(api));
        Set<SlimefunItemId> verifiedMachines = MachineEffectProofVerifier.verified(api);
        ids.addAll(verifiedMachines);
        ids.addAll(CapacitorEffectProofVerifier.verified(api));
        ids.addAll(ComponentEffectProofVerifier.verified(api, verifiedMachines));
        ids.addAll(RuneEffectProofVerifier.verified(api));
        ids.addAll(PlaceableBlockEffectProofVerifier.verified());
        ids.add(SlimefunItemId.parse("slimefun:bucket_of_oil"));
        ids.add(SlimefunItemId.parse("slimefun:bucket_of_fuel"));
        SlimefunItemId nuclear = SlimefunItemId.parse("slimefun:nuclear_reactor");
        SlimefunItemId netherstar = SlimefunItemId.parse("slimefun:netherstar_reactor");
        if (verifiedMachines.contains(nuclear) || verifiedMachines.contains(netherstar)) {
            ids.add(SlimefunItemId.parse("slimefun:reactor_collant_cell"));
            ids.add(SlimefunItemId.parse("slimefun:nether_ice_coolant_cell"));
        }
        return ids;
    }

    private static final List<String> SOULBOUND_AND_BOUND_GEAR = List.of(
            "bound_backpack",
            "soulbound_axe",
            "soulbound_boots",
            "soulbound_bow",
            "soulbound_chestplate",
            "soulbound_elytra",
            "soulbound_helmet",
            "soulbound_hoe",
            "soulbound_leggings",
            "soulbound_pickaxe",
            "soulbound_shovel",
            "soulbound_sword");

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
            "portable_dustbin",
            "cooler",
            "multimeter",
            "seismic_axe",
            "blade_of_vampires",
            "sword_of_beheading",
            "pickaxe_of_the_seeker",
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
            "energy_regulator",
            "glowstone_helmet",
            "glowstone_chestplate",
            "glowstone_leggings",
            "glowstone_boots",
            "rainbow_helmet",
            "rainbow_chestplate",
            "rainbow_leggings",
            "rainbow_boots",
            "scuba_helmet",
            "hazmat_chestplate",
            "hazmat_leggings",
            "solar_helmet",
            "farmer_shoes",
            "infused_magnet",
            "pickaxe_of_vein_mining",
            "climbing_pick",
            "night_vision_goggles",
            "parachute",
            "boots_of_the_stomper",
            "elytra_cap",
            "infused_elytra",
            "magic_eye_of_ender",
            "magnet",
            "cobalt_pickaxe",
            "grandmas_walking_stick",
            "grandpas_walking_stick",
            "hook",
            "portable_crafter",
            "portable_teleporter",
            "gps_marker_tool",
            "gps_emergency_transmitter",
            "staff_elemental",
            "staff_elemental_fire",
            "staff_elemental_storm",
            "staff_elemental_water",
            "staff_elemental_wind",
            "soulbound_trident",
            "tome_of_knowledge_sharing",
            "electro_magnet",
            "diet_cookie");
}