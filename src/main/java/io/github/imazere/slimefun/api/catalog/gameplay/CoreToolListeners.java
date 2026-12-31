package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Registers item-use / tool-damage listeners for core tools, gadgets, talismans, jetpacks,
 * multi-tools, backpacks, and soulbound gear.
 *
 * <p>Backpacks claim right-click (GUI opened by NeoForge backpack bridge). Jetpacks / combat
 * talismans keep use listeners for binding; flight and damage procs live in dedicated bridges.
 * Gold-pan loot and explosive pick/shovel radii are handled by {@code ToolFxGameEvents}.
 */
public final class CoreToolListeners {
    private final List<SlimefunItemId> toolIds = new ArrayList<>();

    public List<SlimefunItemId> toolIds() {
        return Collections.unmodifiableList(toolIds);
    }

    public static CoreToolListeners register(SlimefunApi api) {
        CoreToolListeners pack = new CoreToolListeners();
        for (BackpackSpec spec : BackpackSpec.all().values()) {
            if (!api.menus().hasPreset(spec.id())) {
                api.backpacks().preset(spec.id()).ifPresent(api.menus()::registerPreset);
            }
        }
        for (String path : TOOLS) {
            SlimefunItemId id = SlimefunItemId.parse("slimefun:" + path);
            if (isGeoScanner(path)) {
                // GeoScanBindings registers the scan listener; still bind the item.
            } else if (BackpackSpec.isBackpack(id) || "ender_backpack".equals(path)) {
                // BackpackGameEvents opens storage; addon listener must not count as effect proof.
                api.listeners().onItemUse(id, context -> false);
            } else if (JetpackSpec.isJetpack(id) || JetBootsSpec.isJetBoots(id)) {
                api.listeners().onItemUse(id, context -> false);
            } else if (TalismanSpec.get(id).isPresent()) {
                api.listeners().onItemUse(id, context -> false);
            } else if (NEOFORGE_ITEM_USE_BRIDGE.contains(path)) {
                // Effect handled in NeoForge *GameEvents; avoid stub listeners counting as gameplay.
                api.listeners().onItemUse(id, context -> false);
            } else {
                api.listeners().onItemUse(id, context -> false);
            }
            api.combat().onToolDamage(id, (ctx, amount) -> amount);
            pack.toolIds.add(id);
        }
        return pack;
    }

    private static boolean isGeoScanner(String path) {
        return "portable_geo_scanner".equals(path) || "gps_geo_scanner".equals(path);
    }

    private static final Set<String> NEOFORGE_ITEM_USE_BRIDGE = Set.of(
            "gold_pan",
            "nether_gold_pan",
            "explosive_pickaxe",
            "explosive_shovel",
            "explosive_bow",
            "icy_bow",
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
            "smelters_pickaxe",
            "blade_of_vampires",
            "sword_of_beheading",
            "pickaxe_of_the_seeker",
            "pickaxe_of_vein_mining",
            "seismic_axe",
            "staff_elemental",
            "staff_elemental_fire",
            "staff_elemental_storm",
            "staff_elemental_water",
            "staff_elemental_wind",
            "diet_cookie");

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
            "android_memory_core",
            "angel_talisman",
            "anvil_talisman",
            "armored_jetboots",
            "armored_jetpack",
            "billon_jetboots",
            "billon_jetpack",
            "billon_multi_tool",
            "blade_of_vampires",
            "boots_of_the_stomper",
            "bound_backpack",
            "carbonado_jetboots",
            "carbonado_jetpack",
            "carbonado_multi_tool",
            "caveman_talisman",
            "cobalt_pickaxe",
            "common_talisman",
            "damascus_steel_jetboots",
            "damascus_steel_jetpack",
            "damascus_steel_multi_tool",
            "debug_fish",
            "duralumin_jetboots",
            "duralumin_jetpack",
            "duralumin_multi_tool",
            "elytra_cap",
            "ender_backpack",
            "ender_talisman",
            "farmer_shoes",
            "farmer_talisman",
            "fire_talisman",
            "gilded_backpack",
            "grandmas_walking_stick",
            "grandpas_walking_stick",
            "hazmat_chestplate",
            "hazmat_leggings",
            "hunter_talisman",
            "icy_bow",
            "infused_elytra",
            "knight_talisman",
            "large_backpack",
            "lava_talisman",
            "magic_eye_of_ender",
            "magician_talisman",
            "magnet",
            "medium_backpack",
            "miner_talisman",
            "night_vision_goggles",
            "parachute",
            "pickaxe_of_containment",
            "pickaxe_of_the_seeker",
            "pickaxe_of_vein_mining",
            "radiant_backpack",
            "reinforced_alloy_jetboots",
            "reinforced_alloy_jetpack",
            "reinforced_alloy_multi_tool",
            "restored_backpack",
            "scuba_helmet",
            "seismic_axe",
            "small_backpack",
            "solar_helmet",
            "solder_jetboots",
            "solder_jetpack",
            "solder_multi_tool",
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
            "soulbound_sword",
            "soulbound_trident",
            "staff_elemental",
            "staff_elemental_fire",
            "staff_elemental_storm",
            "staff_elemental_water",
            "staff_elemental_wind",
            "steel_jetboots",
            "steel_jetpack",
            "steel_multi_tool",
            "sword_of_beheading",
            "tape_measure",
            "tome_of_knowledge_sharing",
            "traveller_talisman",
            "warrior_talisman",
            "water_talisman",
            "whirlwind_talisman",
            "wise_talisman",
            "wizard_talisman",
            "woven_backpack");
}
