package io.github.imazere.slimefun.api.catalog;

import java.util.List;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.guide.ItemGroup;
import io.github.imazere.slimefun.api.guide.Research;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.recipe.RecipeIngredient;
import io.github.imazere.slimefun.api.recipe.RecipeType;
import io.github.imazere.slimefun.api.recipe.SlimefunRecipe;

/**
 * Core research / recipe-family / material-recipe seeds from upstream Spigot Slimefun4.
 *
 * <p>Research keys mirror {@code ResearchSetup}; recipe families fill gaps beyond the
 * built-in {@link RecipeType} constants; material recipes are dust→ingot smeltery hooks.
 */
public final class CoreFeatureSeeds {
    private CoreFeatureSeeds() {}

    public static void apply(SlimefunApi api) {
        registerRecipeFamiliesOnly(api);
        registerItemGroups(api);
        api.guide().registerDefaultFlexGroups();
        registerResearches(api);
        CoreUpstreamRecipes.registerAll(api);
        registerNetherIceObtainability(api);
        registerGeoRecipes(api);
        registerMultiblockPlaceableRecipes(api);
        registerFoodComponents(api);
    }

    /** Recipe type stubs used by upstream-shaped {@link CoreUpstreamRecipes}. */
    static void registerRecipeFamiliesOnly(SlimefunApi api) {
        registerTypeIfAbsent(api, new RecipeType("slimefun", "compressor"));
        registerTypeIfAbsent(api, new RecipeType("slimefun", "food_composter"));
        registerTypeIfAbsent(api, new RecipeType("slimefun", "food_fabricator"));
        registerTypeIfAbsent(api, new RecipeType("slimefun", "electric_dust_washer"));
        registerTypeIfAbsent(api, new RecipeType("slimefun", "freezer"));
        registerTypeIfAbsent(api, new RecipeType("slimefun", "geo_miner"));
        registerTypeIfAbsent(api, new RecipeType("slimefun", "gold_pan"));
        registerTypeIfAbsent(api, new RecipeType("slimefun", "heated_pressure_chamber"));
        registerTypeIfAbsent(api, new RecipeType("slimefun", "juicer"));
        registerTypeIfAbsent(api, new RecipeType("slimefun", "nuclear_reactor"));
        registerTypeIfAbsent(api, new RecipeType("slimefun", "ore_washer"));
        registerTypeIfAbsent(api, new RecipeType("slimefun", "pressure_chamber"));
        registerTypeIfAbsent(api, new RecipeType("slimefun", "refinery"));
        registerTypeIfAbsent(api, new RecipeType("slimefun", "barter_drop"));
        registerTypeIfAbsent(api, new RecipeType("slimefun", "interact"));
        registerTypeIfAbsent(api, new RecipeType("slimefun", "mob_drop"));
        registerTypeIfAbsent(api, new RecipeType("slimefun", "multiblock"));
    }

    private static void registerTypeIfAbsent(SlimefunApi api, RecipeType type) {
        if (api.recipes().getType(type.id()).isEmpty()) {
            api.recipes().registerType(type);
        }
    }

    private static void registerItemGroups(SlimefunApi api) {
        api.guide()
                .itemGroups()
                .register(ItemGroup.builder(id("guide_weapons"))
                        .displayName("Weapons")
                        .tier(1)
                        .items(id("sword_of_beheading"), id("blade_of_vampires"), id("seismic_axe"))
                        .build());
        api.guide()
                .itemGroups()
                .register(ItemGroup.builder(id("guide_tools"))
                        .displayName("Tools")
                        .tier(1)
                        .items(id("gold_pan"), id("nether_gold_pan"), id("grappling_hook"), id("smelters_pickaxe"))
                        .build());
        api.guide()
                .itemGroups()
                .register(ItemGroup.builder(id("guide_basic_machines"))
                        .displayName("Basic Machines")
                        .tier(2)
                        .items(
                                id("enhanced_crafting_table"),
                                id("grind_stone"),
                                id("armor_forge"),
                                id("ore_crusher"),
                                id("compressor"),
                                id("smeltery"),
                                id("pressure_chamber"),
                                id("magic_workbench"),
                                id("ore_washer"),
                                id("table_saw"),
                                id("composter"),
                                id("juicer"))
                        .build());
        api.guide()
                .itemGroups()
                .register(ItemGroup.builder(id("guide_electrical_components"))
                        .displayName("Electrical Components")
                        .tier(3)
                        .items(
                                id("basic_circuit_board"),
                                id("advanced_circuit_board"),
                                id("battery"),
                                id("small_capacitor"),
                                id("medium_capacitor"),
                                id("big_capacitor"),
                                id("large_capacitor"),
                                id("carbonado_edged_capacitor"),
                                id("energized_capacitor"),
                                id("electric_motor"),
                                id("electro_magnet"),
                                id("heating_coil"),
                                id("copper_wire"),
                                id("energy_connector"),
                                id("energy_regulator"))
                        .build());
        api.guide()
                .itemGroups()
                .register(ItemGroup.builder(id("guide_ingredients"))
                        .displayName("Misc")
                        .tier(0)
                        .items(
                                id("aluminum_dust"),
                                id("aluminum_ingot"),
                                id("copper_dust"),
                                id("copper_ingot"),
                                id("tin_dust"),
                                id("tin_ingot"),
                                id("zinc_dust"),
                                id("zinc_ingot"),
                                id("silver_dust"),
                                id("silver_ingot"),
                                id("lead_dust"),
                                id("lead_ingot"),
                                id("bronze_ingot"),
                                id("steel_ingot"),
                                id("steel_plate"),
                                id("reinforced_alloy_ingot"))
                        .build());
    }

    private static void registerResearches(SlimefunApi api) {
        research(api, "walking_sticks", "Walking Sticks", 1,
                id("grandmas_walking_stick"),
                        id("grandpas_walking_stick"));
        research(api, "portable_crafter", "Portable Crafter", 1,
                id("portable_crafter"));
        research(api, "fortune_cookie", "Fortune Cookie", 1,
                id("fortune_cookie"));
        research(api, "portable_dustbin", "Portable Dustbin", 2,
                id("portable_dustbin"));
        research(api, "meat_jerky", "Jerkys", 2,
                id("beef_jerky"),
                        id("fish_jerky"),
                        id("rabbit_jerky"),
                        id("mutton_jerky"),
                        id("chicken_jerky"),
                        id("pork_jerky"));
        research(api, "armor_forge", "Armor Crafting", 2,
                id("armor_forge"));
        research(api, "glowstone_armor", "Glowstone Armor", 3,
                id("glowstone_helmet"),
                        id("glowstone_chestplate"),
                        id("glowstone_leggings"),
                        id("glowstone_boots"));
        research(api, "lumps", "Lumps and Magic", 3,
                id("magic_lump_1"),
                        id("magic_lump_2"),
                        id("magic_lump_3"),
                        id("ender_lump_1"),
                        id("ender_lump_2"),
                        id("ender_lump_3"));
        research(api, "ender_backpack", "Ender Backpack", 4,
                id("ender_backpack"));
        research(api, "ender_armor", "Ender Armor", 4,
                id("ender_helmet"),
                        id("ender_chestplate"),
                        id("ender_leggings"),
                        id("ender_boots"));
        research(api, "magic_eye_of_ender", "Magic Eye of Ender", 4,
                id("magic_eye_of_ender"));
        research(api, "magic_sugar", "Magic Sugar", 4,
                id("magic_sugar"));
        research(api, "monster_jerky", "Monster Jerky", 5,
                id("monster_jerky"));
        research(api, "slime_armor", "Slime Armor", 5,
                id("slime_helmet"),
                        id("slime_chestplate"),
                        id("slime_leggings"),
                        id("slime_boots"));
        research(api, "sword_of_beheading", "Sword of Beheading", 6,
                id("sword_of_beheading"));
        research(api, "basic_circuit_board", "Electric Work", 8,
                id("basic_circuit_board"));
        research(api, "advanced_circuit_board", "Advanced Electricity", 9,
                id("advanced_circuit_board"));
        research(api, "smeltery", "Hot Smelting", 10,
                id("smeltery"));
        research(api, "steel", "Steel Age", 11,
                id("steel_ingot"));
        research(api, "misc_power_items", "Important Power-Related Items", 12,
                id("sulfate"),
                        id("power_crystal"));
        research(api, "battery", "Your first Battery", 10,
                id("battery"));
        research(api, "steel_plate", "Steel Plating", 14,
                id("steel_plate"));
        research(api, "steel_thruster", "Steel Thruster", 14,
                id("steel_thruster"));
        research(api, "parachute", "Parachute", 15,
                id("parachute"));
        research(api, "grappling_hook", "Grappling Hook", 15,
                id("grappling_hook"),
                        id("hook"),
                        id("chain"));
        research(api, "jetpacks", "Jetpacks", 22,
                id("duralumin_jetpack"),
                        id("billon_jetpack"),
                        id("solder_jetpack"),
                        id("steel_jetpack"),
                        id("damascus_steel_jetpack"),
                        id("reinforced_alloy_jetpack"));
        research(api, "multitools", "Multi Tools", 18,
                id("duralumin_multi_tool"),
                        id("solder_multi_tool"),
                        id("billon_multi_tool"),
                        id("steel_multi_tool"),
                        id("damascus_steel_multi_tool"),
                        id("reinforced_alloy_multi_tool"));
        research(api, "solar_panel_and_helmet", "Solar Power", 17,
                id("solar_panel"),
                        id("solar_helmet"));
        research(api, "elemental_staff", "Elemental Staves", 17,
                id("staff_elemental"));
        research(api, "grind_stone", "Grind Stone", 4,
                id("grind_stone"));
        research(api, "cactus_armor", "Cactus Suit", 5,
                id("cactus_boots"),
                        id("cactus_chestplate"),
                        id("cactus_helmet"),
                        id("cactus_leggings"));
        research(api, "gold_pan", "Gold Pan", 5,
                id("gold_pan"));
        research(api, "magical_book_cover", "Magical Book Binding", 5,
                id("magical_book_cover"));
        research(api, "slimefun_metals", "New Metals", 6,
                id("copper_ingot"),
                        id("tin_ingot"),
                        id("silver_ingot"),
                        id("lead_ingot"),
                        id("aluminum_ingot"),
                        id("zinc_ingot"),
                        id("magnesium_ingot"));
        research(api, "ore_crusher", "Ore Doubling", 6,
                id("ore_crusher"));
        research(api, "bronze", "Bronze Creation", 8,
                id("bronze_ingot"));
        research(api, "alloys", "Advanced Alloys", 12,
                id("billon_ingot"),
                        id("duralumin_ingot"),
                        id("aluminum_brass_ingot"),
                        id("aluminum_bronze_ingot"),
                        id("solder_ingot"),
                        id("corinthian_bronze_ingot"),
                        id("brass_ingot"));
        research(api, "compressor_and_carbon", "Carbon Creation", 9,
                id("compressor"),
                        id("carbon"));
        research(api, "gilded_iron_armor", "Gilded Iron Armor", 16,
                id("gilded_iron_helmet"),
                        id("gilded_iron_chestplate"),
                        id("gilded_iron_leggings"),
                        id("gilded_iron_boots"));
        research(api, "synthetic_diamond", "Synthetic Diamonds", 10,
                id("compressed_carbon"),
                        id("carbon_chunk"),
                        id("synthetic_diamond"));
        research(api, "pressure_chamber", "Pressure Chamber", 14,
                id("pressure_chamber"));
        research(api, "synthetic_sapphire", "Synthetic Sapphires", 16,
                id("synthetic_sapphire"));
        research(api, "damascus_steel", "Damascus Steel", 17,
                id("damascus_steel_ingot"));
        research(api, "damascus_steel_armor", "Damascus Steel Armor", 18,
                id("damascus_steel_helmet"),
                        id("damascus_steel_chestplate"),
                        id("damascus_steel_leggings"),
                        id("damascus_steel_boots"));
        research(api, "reinforced_alloy", "Reinforced Alloy", 22,
                id("hardened_metal_ingot"),
                        id("reinforced_alloy_ingot"));
        research(api, "carbonado", "Black Diamonds", 26,
                id("raw_carbonado"),
                        id("carbonado"));
        research(api, "magic_workbench", "Magic Workbench", 12,
                id("magic_workbench"));
        research(api, "wind_staff", "Wind Staff", 17,
                id("staff_elemental_wind"));
        research(api, "reinforced_armor", "Reinforced Armor", 26,
                id("reinforced_alloy_helmet"),
                        id("reinforced_alloy_chestplate"),
                        id("reinforced_alloy_leggings"),
                        id("reinforced_alloy_boots"));
        research(api, "ore_washer", "Ore Washer", 5,
                id("ore_washer"),
                        id("stone_chunk"),
                        id("sifted_ore"));
        research(api, "gold_carats", "Pure Gold", 7,
                id("gold_4k"),
                        id("gold_6k"),
                        id("gold_8k"),
                        id("gold_10k"),
                        id("gold_12k"),
                        id("gold_14k"),
                        id("gold_16k"),
                        id("gold_18k"),
                        id("gold_20k"),
                        id("gold_22k"),
                        id("gold_24k"));
        research(api, "silicon", "Silicon Valley", 12,
                id("silicon"),
                        id("ferrosilicon"));
        research(api, "fire_staff", "Fire Staff", 2,
                id("staff_elemental_fire"));
        research(api, "smelters_pickaxe", "Smelters Pickaxe", 17,
                id("smelters_pickaxe"));
        research(api, "common_talisman", "Common Talisman", 14,
                id("common_talisman"));
        research(api, "anvil_talisman", "Talisman of the Anvil", 18,
                id("anvil_talisman"));
        research(api, "miner_talisman", "Talisman of the Miner", 18,
                id("miner_talisman"));
        research(api, "hunter_talisman", "Talisman of the Hunter", 18,
                id("hunter_talisman"));
        research(api, "lava_talisman", "Talisman of the Lava Walker", 18,
                id("lava_talisman"));
        research(api, "water_talisman", "Talisman of the Water Breather", 18,
                id("water_talisman"));
        research(api, "angel_talisman", "Talisman of the Angel", 18,
                id("angel_talisman"));
        research(api, "fire_talisman", "Talisman of the Firefighter", 18,
                id("fire_talisman"));
        research(api, "lava_crystal", "Firey Situation", 14,
                id("lava_crystal"));
        research(api, "magician_talisman", "Talisman of the Magician", 20,
                id("magician_talisman"));
        research(api, "traveller_talisman", "Talisman of the Traveller", 20,
                id("traveller_talisman"));
        research(api, "warrior_talisman", "Talisman of the Warrior", 20,
                id("warrior_talisman"));
        research(api, "knight_talisman", "Talisman of the Knight", 20,
                id("knight_talisman"));
        research(api, "gilded_iron", "Shiny Iron", 11,
                id("gilded_iron"));
        research(api, "synthetic_emerald", "Fake Gem", 17,
                id("synthetic_emerald"));
        research(api, "chainmail_armor", "Chainmail Armor", 8,
                id("chain_helmet"),
                        id("chain_chestplate"),
                        id("chain_leggings"),
                        id("chain_boots"));
        research(api, "whirlwind_talisman", "Talisman of the Whirlwind", 19,
                id("whirlwind_talisman"));
        research(api, "wizard_talisman", "Talisman of the Wizard", 22,
                id("wizard_talisman"));
        research(api, "lumber_axe", "Lumber Axe", 21,
                id("lumber_axe"));
        research(api, "hazmat_suit", "Hazmat Suit", 21,
                id("scuba_helmet"),
                        id("hazmat_chestplate"),
                        id("hazmat_leggings"),
                        id("rubber_boots"));
        research(api, "uranium", "Radioactive", 30,
                id("tiny_uranium"),
                        id("small_uranium"),
                        id("uranium"));
        research(api, "crushed_ore", "Ore Purification", 25,
                id("crushed_ore"),
                        id("pulverized_ore"),
                        id("pure_ore_cluster"));
        research(api, "redstone_alloy", "Redstone Alloy", 16,
                id("redstone_alloy"));
        research(api, "carbonado_tools", "Top Tier Machines", 24,
                id("carbonado_multi_tool"),
                        id("carbonado_jetpack"),
                        id("carbonado_jetboots"));
        research(api, "first_aid", "First Aid", 2,
                id("cloth"),
                        id("rag"),
                        id("bandage"),
                        id("splint"),
                        id("can"),
                        id("vitamins"),
                        id("medicine"));
        research(api, "gold_armor", "Shiny Armor", 13,
                id("gold_12k_helmet"),
                        id("gold_12k_chestplate"),
                        id("gold_12k_leggings"),
                        id("gold_12k_boots"));
        research(api, "night_vision_googles", "Night Vision Goggles", 10,
                id("night_vision_goggles"));
        research(api, "pickaxe_of_containment", "Pickaxe of Containment", 14,
                id("pickaxe_of_containment"),
                        id("broken_spawner"));
        research(api, "table_saw", "Table Saw", 4,
                id("table_saw"));
        research(api, "slime_steel_armor", "Slimy Steel Armor", 27,
                id("slime_steel_helmet"),
                        id("slime_steel_chestplate"),
                        id("slime_steel_leggings"),
                        id("slime_steel_boots"));
        research(api, "blade_of_vampires", "Blade of Vampires", 26,
                id("blade_of_vampires"));
        research(api, "water_staff", "Water Staff", 8,
                id("staff_elemental_water"));
        research(api, "24k_gold_block", "Golden City", 19,
                id("gold_24k_block"));
        research(api, "composter", "Composting Dirt", 3,
                id("composter"));
        research(api, "farmer_shoes", "Farmer Shoes", 4,
                id("farmer_shoes"));
        research(api, "explosive_tools", "Explosive Tools", 30,
                id("explosive_pickaxe"),
                        id("explosive_shovel"));
        research(api, "automated_panning_machine", "Automated Gold Pan", 17,
                id("automated_panning_machine"));
        research(api, "boots_of_the_stomper", "Boots of the Stomper", 19,
                id("boots_of_the_stomper"));
        research(api, "pickaxe_of_the_seeker", "Pickaxe of the Seeker", 19,
                id("pickaxe_of_the_seeker"));
        research(api, "backpacks", "Backpacks", 15,
                id("large_backpack"),
                        id("medium_backpack"),
                        id("small_backpack"));
        research(api, "woven_backpack", "Woven Backpack", 19,
                id("woven_backpack"));
        research(api, "crucible", "Crucible", 13,
                id("crucible"));
        research(api, "gilded_backpack", "Gilded Backpack", 22,
                id("gilded_backpack"));
        research(api, "armored_jetpack", "Armored Jetpack", 27,
                id("armored_jetpack"));
        research(api, "ender_talismans", "Ender Talismans", 28);
        research(api, "nickel_and_cobalt", "Even more Ores", 10,
                id("nickel_ingot"),
                        id("cobalt_ingot"));
        research(api, "magnet", "Magnetic Metals", 16,
                id("magnet"));
        research(api, "infused_magnet", "Infused Magnets", 18,
                id("infused_magnet"));
        research(api, "cobalt_pickaxe", "Speedy Pickaxe", 14,
                id("cobalt_pickaxe"));
        research(api, "essence_of_afterlife", "Necromancy", 19,
                id("necrotic_skull"),
                        id("essence_of_afterlife"));
        research(api, "bound_backpack", "Soulbound Storage", 22,
                id("bound_backpack"));
        research(api, "jetboots", "Jet Boots", 25,
                id("duralumin_jetboots"),
                        id("billon_jetboots"),
                        id("solder_jetboots"),
                        id("steel_jetboots"),
                        id("damascus_steel_jetboots"),
                        id("reinforced_alloy_jetboots"));
        research(api, "armored_jetboots", "Armored Jet Boots", 27,
                id("armored_jetboots"));
        research(api, "seismic_axe", "Seismic Axe", 29,
                id("seismic_axe"));
        research(api, "pickaxe_of_vein_mining", "Pickaxe of Vein Mining", 29,
                id("pickaxe_of_vein_mining"));
        research(api, "bound_weapons", "Soulbound Weapons", 29,
                id("soulbound_sword"),
                        id("soulbound_bow"),
                        id("soulbound_trident"));
        research(api, "bound_tools", "Soulbound Tools", 29,
                id("soulbound_pickaxe"),
                        id("soulbound_axe"),
                        id("soulbound_shovel"),
                        id("soulbound_hoe"));
        research(api, "bound_armor", "Soulbound Armor", 29,
                id("soulbound_helmet"),
                        id("soulbound_chestplate"),
                        id("soulbound_leggings"),
                        id("soulbound_boots"));
        research(api, "juicer", "Delicious Drinks", 29,
                id("juicer"),
                        id("apple_juice"),
                        id("melon_juice"),
                        id("carrot_juice"),
                        id("pumpkin_juice"),
                        id("sweet_berry_juice"),
                        id("glow_berry_juice"));
        research(api, "repaired_spawner", "Repairing Spawners", 15,
                id("reinforced_spawner"));
        research(api, "enhanced_furnace", "Enhanced Furnace", 7,
                id("enhanced_furnace"),
                        id("enhanced_furnace_2"));
        research(api, "more_enhanced_furnaces", "Better Furnaces", 18,
                id("enhanced_furnace_3"),
                        id("enhanced_furnace_4"),
                        id("enhanced_furnace_5"),
                        id("enhanced_furnace_6"),
                        id("enhanced_furnace_7"));
        research(api, "high_tier_enhanced_furnaces", "High Tier Furnace", 29,
                id("enhanced_furnace_8"),
                        id("enhanced_furnace_9"),
                        id("enhanced_furnace_10"),
                        id("enhanced_furnace_11"));
        research(api, "reinforced_furnace", "Reinforced Furnace", 32,
                id("reinforced_furnace"));
        research(api, "carbonado_furnace", "Carbonado Edged Furnace", 35,
                id("carbonado_edged_furnace"));
        research(api, "electric_motor", "Heating up", 32,
                id("electro_magnet"),
                        id("electric_motor"),
                        id("heating_coil"));
        research(api, "block_placer", "Block Placer", 17,
                id("block_placer"));
        research(api, "scroll_of_dimensional_teleposition", "Turning things around", 38,
                id("scroll_of_dimensional_teleposition"));
        research(api, "special_bows", "Robin Hood", 22,
                id("explosive_bow"),
                        id("icy_bow"));
        research(api, "tome_of_knowledge_sharing", "Sharing with friends", 30,
                id("tome_of_knowledge_sharing"));
        research(api, "flask_of_knowledge", "XP Storage", 13,
                id("flask_of_knowledge"));
        research(api, "hardened_glass", "Withstanding Explosions", 15,
                id("reinforced_plate"),
                        id("hardened_glass"));
        research(api, "golden_apple_juice", "Golden potion", 24,
                id("golden_apple_juice"));
        research(api, "cooler", "Portable Beverages", 24,
                id("cooling_unit"),
                        id("cooler"));
        research(api, "ancient_altar", "Ancient Altar", 15,
                id("ancient_pedestal"),
                        id("ancient_altar"));
        research(api, "wither_proof_obsidian", "Wither-Proof Obsidian", 21,
                id("wither_proof_obsidian"));
        research(api, "ancient_runes", "Elemental Runes", 15,
                id("blank_rune"),
                        id("ancient_rune_earth"),
                        id("ancient_rune_water"),
                        id("ancient_rune_air"),
                        id("ancient_rune_fire"));
        research(api, "special_runes", "Purple Runes", 18,
                id("ancient_rune_ender"),
                        id("ancient_rune_rainbow"));
        research(api, "infernal_bonemeal", "Infernal Bonemeal", 12,
                id("infernal_bonemeal"));
        research(api, "rainbow_blocks", "Rainbow Blocks", 24,
                id("rainbow_clay"),
                        id("rainbow_glass"),
                        id("rainbow_glass_pane"),
                        id("rainbow_wool"),
                        id("rainbow_concrete"),
                        id("rainbow_glazed_terracotta"));
        research(api, "infused_hopper", "Infused Hopper", 22,
                id("infused_hopper"));
        research(api, "wither_proof_glass", "Wither-Proof Glass", 20,
                id("wither_proof_glass"));
        research(api, "duct_tape", "Duct Tape", 14,
                id("duct_tape"));
        research(api, "plastic_sheet", "Plastic", 25,
                id("plastic_sheet"));
        research(api, "android_memory_core", "Memory Core", 28,
                id("android_memory_core"));
        research(api, "oil", "Oil", 30,
                id("bucket_of_oil"),
                        id("oil_pump"));
        research(api, "fuel", "Fuel", 30,
                id("bucket_of_fuel"),
                        id("refinery"));
        research(api, "hologram_projector", "Holograms", 36,
                id("hologram_projector"));
        research(api, "capacitors", "Tier 1 Capacitors", 25,
                id("small_capacitor"),
                        id("medium_capacitor"),
                        id("big_capacitor"));
        research(api, "high_tier_capacitors", "Tier 2 Capacitors", 32,
                id("large_capacitor"),
                        id("carbonado_edged_capacitor"));
        research(api, "solar_generators", "Solar Power Plant", 14,
                id("solar_generator"));
        research(api, "electric_furnaces", "Powered Furnace", 15,
                id("electric_furnace"));
        research(api, "electric_ore_grinding", "Crushing and Grinding", 20,
                id("electric_ore_grinder"),
                        id("electric_ingot_pulverizer"));
        research(api, "heated_pressure_chamber", "Heated Pressure Chamber", 22,
                id("heated_pressure_chamber"));
        research(api, "coal_generator", "Coal Generator", 14,
                id("coal_generator"));
        research(api, "bio_reactor", "Bio-Reactor", 18,
                id("bio_reactor"));
        research(api, "auto_enchanting", "Automatic Enchanting and Disenchanting", 24,
                id("auto_enchanter"),
                        id("auto_disenchanter"));
        research(api, "auto_anvil", "Automatic Anvil", 34,
                id("auto_anvil"),
                        id("auto_anvil_2"));
        research(api, "multimeter", "Power Measurement", 10,
                id("multimeter"));
        research(api, "gps_setup", "Basic GPS Setup", 28,
                id("gps_transmitter"),
                        id("gps_control_panel"),
                        id("gps_marker_tool"));
        research(api, "gps_emergency_transmitter", "GPS Emergency Waypoint", 30,
                id("gps_emergency_transmitter"));
        research(api, "programmable_androids", "Programmable Androids", 50,
                id("programmable_android"),
                        id("programmable_android_farmer"),
                        id("programmable_android_butcher"),
                        id("programmable_android_fisherman"),
                        id("programmable_android_miner"),
                        id("programmable_android_woodcutter"));
        research(api, "android_interfaces", "Android Interfaces", 26,
                id("android_interface_fuel"),
                        id("android_interface_items"));
        research(api, "geo_scanner", "GEO-Scans", 30,
                id("gps_geo_scanner"),
                        id("portable_geo_scanner"));
        research(api, "combustion_reactor", "Combustion Reactor", 38,
                id("combustion_reactor"));
        research(api, "teleporter", "Teleporter Base Components", 42,
                id("gps_teleportation_matrix"),
                        id("gps_teleporter_pylon"));
        research(api, "teleporter_activation_plates", "Teleporter Activation", 36,
                id("gps_activation_device_personal"),
                        id("gps_activation_device_shared"));
        research(api, "better_solar_generators", "Upgraded Solar Generators", 28,
                id("solar_generator_2"),
                        id("solar_generator_3"));
        research(api, "better_gps_transmitters", "Upgraded Transmitters", 36,
                id("gps_transmitter_2"),
                        id("gps_transmitter_3"));
        research(api, "elevator", "Elevators", 28,
                id("elevator_plate"));
        research(api, "energized_solar_generator", "Full-Time Solar Power", 44,
                id("solar_generator_4"));
        research(api, "energized_gps_transmitter", "Top Tier Transmitter", 44,
                id("gps_transmitter_4"));
        research(api, "energy_regulator", "Energy Networks 101", 6,
                id("energy_regulator"));
        research(api, "butcher_androids", "Butcher Androids", 32,
                id("programmable_android_butcher"));
        research(api, "organic_food", "Organic Food", 25,
                id("food_fabricator"),
                        id("organic_food_wheat"),
                        id("organic_food_carrot"),
                        id("organic_food_potato"),
                        id("organic_food_seeds"),
                        id("organic_food_beetroot"),
                        id("organic_food_melon"),
                        id("organic_food_apple"),
                        id("organic_food_sweet_berries"),
                        id("organic_food_kelp"),
                        id("organic_food_cocoa"),
                        id("organic_food_seagrass"));
        research(api, "auto_breeder", "Automated Feeding", 25,
                id("auto_breeder"));
        research(api, "advanced_android", "Advanced Androids", 60,
                id("programmable_android_2"));
        research(api, "advanced_butcher_android", "Advanced Androids - Butcher", 30,
                id("programmable_android_2_butcher"));
        research(api, "advanced_fisherman_android", "Advanced Androids - Fisherman", 30,
                id("programmable_android_2_fisherman"));
        research(api, "animal_growth_accelerator", "Animal Growth Manipulation", 32,
                id("animal_growth_accelerator"));
        research(api, "xp_collector", "XP Collector", 36,
                id("xp_collector"));
        research(api, "organic_fertilizer", "Organic Fertilizer", 36,
                id("food_composter"),
                        id("fertilizer_wheat"),
                        id("fertilizer_carrot"),
                        id("fertilizer_potato"),
                        id("fertilizer_seeds"),
                        id("fertilizer_beetroot"),
                        id("fertilizer_melon"),
                        id("fertilizer_apple"),
                        id("fertilizer_sweet_berries"),
                        id("fertilizer_kelp"),
                        id("fertilizer_cocoa"),
                        id("fertilizer_seagrass"));
        research(api, "crop_growth_accelerator", "Crop Growth Acceleration", 40,
                id("crop_growth_accelerator"));
        research(api, "better_crop_growth_accelerator", "Upgraded Crop Growth Accelerator", 44,
                id("crop_growth_accelerator_2"));
        research(api, "reactor_essentials", "Reactor Essentials", 36,
                id("reactor_collant_cell"),
                        id("neptunium"),
                        id("plutonium"));
        research(api, "nuclear_reactor", "Nuclear Power Plant", 48,
                id("nuclear_reactor"));
        research(api, "freezer", "Mr Freeze", 20,
                id("freezer"));
        research(api, "cargo_basics", "Cargo Basics", 30,
                id("cargo_motor"),
                        id("cargo_manager"),
                        id("cargo_node"));
        research(api, "cargo_nodes", "Cargo Setup", 30,
                id("cargo_node_input"),
                        id("cargo_node_output"));
        research(api, "electric_ingot_machines", "Electric Ingot Fabrication", 18,
                id("electric_gold_pan"),
                        id("electric_dust_washer"),
                        id("electric_ingot_factory"));
        research(api, "medium_tier_electric_ingot_machines", "Fast Ingot Fabrication", 25,
                id("electric_gold_pan_2"),
                        id("electric_dust_washer_2"),
                        id("electric_ingot_factory_2"),
                        id("electric_ore_grinder_2"));
        research(api, "high_tier_electric_ingot_machines", "Super Fast Ingot Fabrication", 32,
                id("electric_gold_pan_3"),
                        id("electric_dust_washer_3"),
                        id("electric_ingot_factory_3"),
                        id("electric_ore_grinder_3"));
        research(api, "better_food_fabricator", "Upgraded Food Fabrication", 28,
                id("food_fabricator_2"),
                        id("food_composter_2"));
        research(api, "reactor_access_port", "Reactor Interaction", 18,
                id("reactor_access_port"));
        research(api, "fluid_pump", "Fluid Pump", 28,
                id("fluid_pump"));
        research(api, "better_freezer", "Upgraded Freezer", 29,
                id("freezer_2"),
                        id("freezer_3"));
        research(api, "boosted_uranium", "Never-Ending Circle", 30,
                id("boosted_uranium"));
        research(api, "trash_can", "Trash", 8,
                id("trash_can_block"));
        research(api, "advanced_output_node", "Advanced Output Node", 24,
                id("cargo_node_output_advanced"));
        research(api, "carbon_press", "Carbon Press", 28,
                id("carbon_press"));
        research(api, "electric_smeltery", "Electric Smeltery", 28,
                id("electric_smeltery"));
        research(api, "better_electric_furnace", "Upgraded Electric Furnace", 20,
                id("electric_furnace_2"),
                        id("electric_furnace_3"));
        research(api, "better_carbon_press", "Upgraded Carbon Press", 26,
                id("carbon_press_2"));
        research(api, "empowered_android", "Empowered Androids", 60,
                id("programmable_android_3"));
        research(api, "empowered_butcher_android", "Empowered Androids - Butcher", 30,
                id("programmable_android_3_butcher"));
        research(api, "empowered_fisherman_android", "Empowered Androids - Fisherman", 30,
                id("programmable_android_3_fisherman"));
        research(api, "high_tier_carbon_press", "Ultimate Carbon Press", 32,
                id("carbon_press_3"));
        research(api, "wither_assembler", "Automated Wither Killer", 35,
                id("wither_assembler"));
        research(api, "better_heated_pressure_chamber", "Upgraded Heated Pressure Chamber", 20,
                id("heated_pressure_chamber_2"));
        research(api, "elytra", "Elytras", 20,
                id("elytra_scale"),
                        id("elytra"));
        research(api, "special_elytras", "Special Elytras", 30,
                id("infused_elytra"),
                        id("soulbound_elytra"));
        research(api, "electric_crucible", "Electrified Crucible", 26,
                id("electrified_crucible"));
        research(api, "better_electric_crucibles", "Hot Crucibles", 30,
                id("electrified_crucible_2"),
                        id("electrified_crucible_3"));
        research(api, "advanced_electric_smeltery", "Advanced Electric Smeltery", 28,
                id("electric_smeltery_2"));
        research(api, "advanced_farmer_android", "Advanced Androids - Farmer", 30,
                id("programmable_android_2_farmer"));
        research(api, "lava_generator", "Lava Generator", 16,
                id("lava_generator"));
        research(api, "nether_ice", "Nether Ice Coolant", 45,
                id("nether_ice"),
                        id("enriched_nether_ice"),
                        id("nether_ice_coolant_cell"));
        research(api, "nether_star_reactor", "Nether Star Reactor", 60,
                id("netherstar_reactor"));
        research(api, "blistering_ingots", "Blistering Radioactivity", 38,
                id("blistering_ingot"),
                        id("blistering_ingot_2"),
                        id("blistering_ingot_3"));
        research(api, "automatic_ignition_chamber", "Automatic Ignition Chamber", 12,
                id("ignition_chamber"));
        research(api, "output_chest", "Basic machinery output chest", 20,
                id("output_chest"));
        research(api, "copper_wire", "Thinned-down Conductivity", 15,
                id("copper_wire"));
        research(api, "radiant_backpack", "Radiant Backpack", 25,
                id("radiant_backpack"));
        research(api, "auto_drier", "A Dry Day", 15,
                id("auto_drier"));
        research(api, "diet_cookie", "Diet Cookie", 3,
                id("diet_cookie"));
        research(api, "storm_staff", "Storm Staff", 30,
                id("staff_elemental_storm"));
        research(api, "soulbound_rune", "Soulbound Rune", 60,
                id("ancient_rune_soulbound"));
        research(api, "geo_miner", "GEO-Miner", 24,
                id("geo_miner"));
        research(api, "lightning_rune", "Lightning Rune", 24,
                id("ancient_rune_lightning"));
        research(api, "totem_of_undying", "Totem of Undying", 36,
                id("totem_of_undying"));
        research(api, "charging_bench", "Charging Bench", 8,
                id("charging_bench"));
        research(api, "nether_gold_pan", "Nether Gold Pan", 8,
                id("nether_gold_pan"));
        research(api, "electric_press", "Electric Press", 16,
                id("electric_press"),
                        id("electric_press_2"));
        research(api, "magnesium_generator", "Power from Magnesium", 20,
                id("magnesium_salt"),
                        id("magnesium_generator"));
        research(api, "kelp_cookie", "Tasty Kelp", 4,
                id("kelp_cookie"));
        research(api, "makeshift_smeltery", "Improvised Smeltery", 6,
                id("makeshift_smeltery"));
        research(api, "tree_growth_accelerator", "Faster Trees", 18,
                id("tree_growth_accelerator"));
        research(api, "industrial_miner", "Industrial Mining", 28,
                id("industrial_miner"));
        research(api, "advanced_industrial_miner", "Better Mining", 36,
                id("advanced_industrial_miner"));
        research(api, "magical_zombie_pills", "De-Zombification", 22,
                id("magical_zombie_pills"));
        research(api, "auto_brewer", "Industrial Brewery", 30,
                id("auto_brewer"));
        research(api, "enchantment_rune", "Ancient Enchanting", 24,
                id("magical_glass"),
                        id("ancient_rune_enchantment"));
        research(api, "lead_clothing", "Lead Clothing", 14,
                id("reinforced_cloth"));
        research(api, "tape_measure", "Tape Measure", 7,
                id("tape_measure"));
        research(api, "iron_golem_assembler", "Automated Iron Golems", 30,
                id("iron_golem_assembler"));
        research(api, "shulker_shell", "Synthetic Shulkers", 30,
                id("synthetic_shulker_shell"));
        research(api, "villager_rune", "Reset Villager Trades", 26,
                id("ancient_rune_villagers"),
                        id("strange_nether_goo"));
        research(api, "climbing_pick", "Block Raider", 20,
                id("climbing_pick"));
        research(api, "even_higher_tier_capacitors", "Tier 3 Capacitors", 40,
                id("energized_capacitor"));
        research(api, "caveman_talisman", "Talisman of the Caveman", 20,
                id("caveman_talisman"));
        research(api, "elytra_cap", "Crash Gear", 20,
                id("elytra_cap"));
        research(api, "energy_connectors", "Wired Connections", 12,
                id("energy_connector"));
        research(api, "bee_armor", "Bee Armor", 24,
                id("bee_helmet"),
                        id("bee_wings"),
                        id("bee_leggings"),
                        id("bee_boots"));
        research(api, "wise_talisman", "Talisman of the Wise", 20,
                id("wise_talisman"));
        research(api, "book_binder", "Enchantment Book Binding", 26,
                id("book_binder"));
        research(api, "auto_crafting", "Automatic Crafting", 30,
                id("crafting_motor"),
                        id("vanilla_auto_crafter"),
                        id("enhanced_auto_crafter"),
                        id("armor_auto_crafter"));
        research(api, "produce_collector", "Automatic Milking", 20,
                id("produce_collector"));
        research(api, "improved_generators", "Improved Generators", 24,
                id("coal_generator_2"),
                        id("lava_generator_2"));
        research(api, "ingredients_and_cheese", "Slimefun Cuisine", 5,
                id("salt"),
                        id("wheat_flour"),
                        id("heavy_cream"),
                        id("cheese"),
                        id("butter"));
        research(api, "medium_tier_auto_enchanting", "Fast Automatic Enchanting and Disenchanting", 48,
                id("auto_enchanter_2"),
                        id("auto_disenchanter_2"));
        research(api, "portable_teleporter", "Teleportation from Anywhere", 42,
                id("portable_teleporter"));
        research(api, "trident", "Trident", 20,
                id("trident"));
        research(api, "farmer_talisman", "Talisman of the Farmer", 18,
                id("farmer_talisman"));
        research(api, "rainbow_armor", "I wanna see the rainbow high in the sky", 22,
                id("rainbow_helmet"),
                        id("rainbow_chestplate"),
                        id("rainbow_leggings"),
                        id("rainbow_boots"));
    }

    private static void research(
            SlimefunApi api, String key, String displayName, int cost,
            SlimefunItemId... unlocks) {
        // Upstream NamespacedKey path is the research key itself (slimefun:<key>).
        Research.Builder builder = Research.builder(id(key))
                .displayName(displayName)
                .cost(cost);
        for (SlimefunItemId unlock : unlocks) {
            builder.unlock(unlock);
        }
        api.guide().researches().register(builder.build());
    }

    private static void registerFoodComponents(SlimefunApi api) {
        bindVanillaEdible(api, "fortune_cookie", "minecraft:cookie", 2, 0.1f);
        api.foods()
                .register(io.github.imazere.slimefun.api.food.FoodComponent.builder(id("medicine"))
                        .nutrition(0)
                        .saturation(0f)
                        .alwaysEdible(true)
                        .eatSeconds(2)
                        .build());
        bindVanillaEdible(api, "christmas_cookie", "minecraft:cookie", 2, 0.1f);
        bindVanillaEdible(api, "christmas_cake", "minecraft:pumpkin_pie", 8, 0.3f);
        bindVanillaEdible(api, "christmas_fruit_cake", "minecraft:pumpkin_pie", 8, 0.3f);
        bindVanillaEdible(api, "christmas_apple_pie", "minecraft:pumpkin_pie", 8, 0.3f);
        bindVanillaEdible(api, "easter_apple_pie", "minecraft:pumpkin_pie", 8, 0.3f);
        bindVanillaEdible(api, "christmas_caramel_apple", "minecraft:apple", 4, 0.3f);
        bindVanillaEdible(api, "christmas_chocolate_apple", "minecraft:apple", 4, 0.3f);
        bindVanillaEdible(api, "kelp_cookie", "minecraft:cookie", 2, 0.1f);
        bindVanillaEdible(api, "carrot_pie", "minecraft:pumpkin_pie", 8, 0.3f);
        bindVanillaEdibleNoAlwaysEdible(api, "beef_jerky", "minecraft:cooked_beef", 8, 0.8f);
        bindVanillaEdibleNoAlwaysEdible(api, "pork_jerky", "minecraft:cooked_porkchop", 8, 0.8f);
        bindVanillaEdibleNoAlwaysEdible(api, "chicken_jerky", "minecraft:cooked_chicken", 6, 0.6f);
        bindVanillaEdibleNoAlwaysEdible(api, "mutton_jerky", "minecraft:cooked_mutton", 6, 0.8f);
        bindVanillaEdibleNoAlwaysEdible(api, "rabbit_jerky", "minecraft:cooked_rabbit", 5, 0.6f);
        bindVanillaEdibleNoAlwaysEdible(api, "fish_jerky", "minecraft:cooked_cod", 5, 0.6f);
        bindVanillaEdibleNoAlwaysEdible(api, "monster_jerky", "minecraft:rotten_flesh", 4, 0.1f);
        registerJuices(api);
        api.foods()
                .register(io.github.imazere.slimefun.api.food.FoodComponent.builder(id("diet_cookie"))
                        .nutrition(0)
                        .saturation(0f)
                        .alwaysEdible(true)
                        .effect(io.github.imazere.slimefun.api.food.FoodEffect.of(
                                "minecraft:levitation", 60, 1))
                        .build());
    }

    private static void food(SlimefunApi api, String path, int nutrition, float saturation) {
        api.foods()
                .register(io.github.imazere.slimefun.api.food.FoodComponent.builder(id(path))
                        .nutrition(nutrition)
                        .saturation(saturation)
                        .alwaysEdible(true)
                        .build());
    }

    private static void bindVanillaEdible(
            SlimefunApi api, String path, String unusedPrototype, int nutrition, float saturation) {
        api.foods()
                .register(io.github.imazere.slimefun.api.food.FoodComponent.builder(id(path))
                        .nutrition(nutrition)
                        .saturation(saturation)
                        .alwaysEdible(true)
                        .build());
    }

    private static void registerJuices(SlimefunApi api) {
        for (String path :
                java.util.List.of(
                        "apple_juice",
                        "carrot_juice",
                        "melon_juice",
                        "pumpkin_juice",
                        "sweet_berry_juice",
                        "glow_berry_juice",
                        "golden_apple_juice",
                        "christmas_milk",
                        "christmas_chocolate_milk",
                        "christmas_egg_nog",
                        "christmas_apple_cider",
                        "christmas_hot_chocolate")) {
            api.foods()
                    .register(io.github.imazere.slimefun.api.food.FoodComponent.builder(id(path))
                            .nutrition(0)
                            .saturation(0f)
                            .alwaysEdible(true)
                            .eatSeconds(2)
                            .build());
        }
    }

    private static void bindVanillaEdibleNoAlwaysEdible(
            SlimefunApi api, String path, String unusedPrototype, int nutrition, float saturation) {
        api.foods()
                .register(io.github.imazere.slimefun.api.food.FoodComponent.builder(id(path))
                        .nutrition(nutrition)
                        .saturation(saturation)
                        .alwaysEdible(false)
                        .build());
    }

    /**
     * Multiblock placeables crafted on the enhanced crafting table (or vanilla crafting table +
     * dispenser bootstrap) using upstream 3×3 multiblock build grids.
     */
    private static void registerMultiblockPlaceableRecipes(SlimefunApi api) {
        RecipeType ect = RecipeType.ENHANCED_CRAFTING_TABLE;
        registerMultiblockBuild(
                api,
                "enhanced_crafting_table",
                RecipeIngredient.EMPTY_SLOT,
                RecipeIngredient.EMPTY_SLOT,
                RecipeIngredient.EMPTY_SLOT,
                RecipeIngredient.EMPTY_SLOT,
                RecipeIngredient.ofVanilla("minecraft:crafting_table"),
                RecipeIngredient.EMPTY_SLOT,
                RecipeIngredient.EMPTY_SLOT,
                RecipeIngredient.ofVanilla("minecraft:dispenser"),
                RecipeIngredient.EMPTY_SLOT);
        registerMultiblockBuild(
                api,
                "makeshift_smeltery",
                RecipeIngredient.EMPTY_SLOT,
                RecipeIngredient.ofVanilla("minecraft:oak_fence"),
                RecipeIngredient.EMPTY_SLOT,
                RecipeIngredient.ofVanilla("minecraft:bricks"),
                RecipeIngredient.ofVanilla("minecraft:dispenser"),
                RecipeIngredient.ofVanilla("minecraft:bricks"),
                RecipeIngredient.EMPTY_SLOT,
                RecipeIngredient.ofVanilla("minecraft:flint_and_steel"),
                RecipeIngredient.EMPTY_SLOT);
        registerMultiblockBuild(
                api,
                "smeltery",
                RecipeIngredient.EMPTY_SLOT,
                RecipeIngredient.ofVanilla("minecraft:nether_brick_fence"),
                RecipeIngredient.EMPTY_SLOT,
                RecipeIngredient.ofVanilla("minecraft:nether_bricks"),
                RecipeIngredient.ofVanilla("minecraft:dispenser"),
                RecipeIngredient.ofVanilla("minecraft:nether_bricks"),
                RecipeIngredient.EMPTY_SLOT,
                RecipeIngredient.ofVanilla("minecraft:flint_and_steel"),
                RecipeIngredient.EMPTY_SLOT);
        registerMultiblockBuild(
                api,
                "grind_stone",
                RecipeIngredient.EMPTY_SLOT,
                RecipeIngredient.EMPTY_SLOT,
                RecipeIngredient.EMPTY_SLOT,
                RecipeIngredient.EMPTY_SLOT,
                RecipeIngredient.ofVanilla("minecraft:oak_fence"),
                RecipeIngredient.EMPTY_SLOT,
                RecipeIngredient.EMPTY_SLOT,
                RecipeIngredient.ofVanilla("minecraft:dispenser"),
                RecipeIngredient.EMPTY_SLOT);
        registerMultiblockBuild(
                api,
                "ore_crusher",
                RecipeIngredient.EMPTY_SLOT,
                RecipeIngredient.EMPTY_SLOT,
                RecipeIngredient.EMPTY_SLOT,
                RecipeIngredient.EMPTY_SLOT,
                RecipeIngredient.ofVanilla("minecraft:nether_brick_fence"),
                RecipeIngredient.EMPTY_SLOT,
                RecipeIngredient.ofVanilla("minecraft:iron_bars"),
                RecipeIngredient.ofVanilla("minecraft:dispenser"),
                RecipeIngredient.ofVanilla("minecraft:iron_bars"));
        registerMultiblockBuild(
                api,
                "compressor",
                RecipeIngredient.EMPTY_SLOT,
                RecipeIngredient.EMPTY_SLOT,
                RecipeIngredient.EMPTY_SLOT,
                RecipeIngredient.EMPTY_SLOT,
                RecipeIngredient.ofVanilla("minecraft:nether_brick_fence"),
                RecipeIngredient.EMPTY_SLOT,
                RecipeIngredient.ofVanilla("minecraft:piston"),
                RecipeIngredient.ofVanilla("minecraft:dispenser"),
                RecipeIngredient.ofVanilla("minecraft:piston"));
        registerMultiblockBuild(
                api,
                "armor_forge",
                RecipeIngredient.EMPTY_SLOT,
                RecipeIngredient.EMPTY_SLOT,
                RecipeIngredient.EMPTY_SLOT,
                RecipeIngredient.EMPTY_SLOT,
                RecipeIngredient.ofVanilla("minecraft:anvil"),
                RecipeIngredient.EMPTY_SLOT,
                RecipeIngredient.EMPTY_SLOT,
                RecipeIngredient.ofVanilla("minecraft:dispenser"),
                RecipeIngredient.EMPTY_SLOT);
        registerMultiblockBuild(
                api,
                "magic_workbench",
                RecipeIngredient.EMPTY_SLOT,
                RecipeIngredient.EMPTY_SLOT,
                RecipeIngredient.EMPTY_SLOT,
                RecipeIngredient.EMPTY_SLOT,
                RecipeIngredient.EMPTY_SLOT,
                RecipeIngredient.EMPTY_SLOT,
                RecipeIngredient.ofVanilla("minecraft:bookshelf"),
                RecipeIngredient.ofVanilla("minecraft:crafting_table"),
                RecipeIngredient.ofVanilla("minecraft:dispenser"));
        registerMultiblockBuild(
                api,
                "pressure_chamber",
                RecipeIngredient.ofVanilla("minecraft:smooth_stone_slab"),
                RecipeIngredient.ofVanilla("minecraft:dispenser"),
                RecipeIngredient.ofVanilla("minecraft:smooth_stone_slab"),
                RecipeIngredient.ofVanilla("minecraft:piston"),
                RecipeIngredient.ofVanilla("minecraft:glass"),
                RecipeIngredient.ofVanilla("minecraft:piston"),
                RecipeIngredient.ofVanilla("minecraft:piston"),
                RecipeIngredient.ofVanilla("minecraft:cauldron"),
                RecipeIngredient.ofVanilla("minecraft:piston"));
        registerMultiblockBuild(
                api,
                "ore_washer",
                RecipeIngredient.EMPTY_SLOT,
                RecipeIngredient.ofVanilla("minecraft:dispenser"),
                RecipeIngredient.EMPTY_SLOT,
                RecipeIngredient.EMPTY_SLOT,
                RecipeIngredient.ofVanilla("minecraft:oak_fence"),
                RecipeIngredient.EMPTY_SLOT,
                RecipeIngredient.EMPTY_SLOT,
                RecipeIngredient.ofVanilla("minecraft:cauldron"),
                RecipeIngredient.EMPTY_SLOT);
        api.recipes()
                .register(SlimefunRecipe.ofIngredients(
                        id("table_saw"),
                        ect,
                        RecipeIngredient.ofVanilla("minecraft:stonecutter"),
                        RecipeIngredient.ofVanilla("minecraft:oak_planks"),
                        RecipeIngredient.ofVanilla("minecraft:iron_ingot")));
        api.recipes()
                .register(SlimefunRecipe.ofIngredients(
                        id("composter"),
                        ect,
                        RecipeIngredient.ofVanilla("minecraft:composter"),
                        RecipeIngredient.ofVanilla("minecraft:oak_planks"),
                        RecipeIngredient.ofVanilla("minecraft:bone_meal")));
        api.recipes()
                .register(SlimefunRecipe.ofIngredients(
                        id("juicer"),
                        ect,
                        RecipeIngredient.ofVanilla("minecraft:glass_bottle"),
                        RecipeIngredient.ofVanilla("minecraft:iron_bars"),
                        RecipeIngredient.ofVanilla("minecraft:hopper")));
        api.recipes()
                .register(SlimefunRecipe.ofIngredients(
                        id("ancient_altar"),
                        ect,
                        RecipeIngredient.ofVanilla("minecraft:enchanting_table"),
                        RecipeIngredient.ofVanilla("minecraft:obsidian"),
                        RecipeIngredient.ofVanilla("minecraft:purpur_block")));
        api.recipes()
                .register(SlimefunRecipe.ofIngredients(
                        id("ancient_pedestal"),
                        ect,
                        RecipeIngredient.ofVanilla("minecraft:stone_bricks"),
                        RecipeIngredient.ofVanilla("minecraft:chiseled_stone_bricks"),
                        RecipeIngredient.ofVanilla("minecraft:stone_pressure_plate")));
        api.recipes()
                .register(SlimefunRecipe.ofIngredients(
                        id("automated_panning_machine"),
                        ect,
                        RecipeIngredient.ofVanilla("minecraft:hopper"),
                        RecipeIngredient.ofVanilla("minecraft:iron_block"),
                        RecipeIngredient.ofVanilla("minecraft:grindstone")));
        api.recipes()
                .register(SlimefunRecipe.ofIngredients(
                        id("industrial_miner"),
                        ect,
                        RecipeIngredient.ofVanilla("minecraft:iron_block"),
                        RecipeIngredient.ofVanilla("minecraft:dropper"),
                        RecipeIngredient.ofVanilla("minecraft:diamond_pickaxe")));
        api.recipes()
                .register(SlimefunRecipe.ofIngredients(
                        id("advanced_industrial_miner"),
                        ect,
                        RecipeIngredient.ofSlimefun(id("industrial_miner")),
                        RecipeIngredient.ofVanilla("minecraft:netherite_ingot"),
                        RecipeIngredient.ofVanilla("minecraft:beacon")));
        api.recipes()
                .register(SlimefunRecipe.ofIngredients(
                        id("restored_backpack"),
                        RecipeType.ENHANCED_CRAFTING_TABLE,
                        RecipeIngredient.ofVanilla("minecraft:chest"),
                        RecipeIngredient.ofSlimefun(id("cloth")),
                        RecipeIngredient.ofSlimefun(id("duct_tape"))));
    }

    private static void registerMultiblockBuild(
            SlimefunApi api, String resultPath, RecipeIngredient... grid) {
        if (grid.length != 9) {
            throw new IllegalArgumentException("multiblock build grid needs 9 slots: " + resultPath);
        }
        api.recipes()
                .register(SlimefunRecipe.ofIngredients(
                        id(resultPath), RecipeType.ENHANCED_CRAFTING_TABLE, grid));
    }

    private static void registerNetherIceObtainability(SlimefunApi api) {
        api.recipes()
                .register(SlimefunRecipe.ofIngredients(
                        id("nether_ice"),
                        RecipeType.MACHINE,
                        RecipeIngredient.ofVanilla("minecraft:packed_ice"),
                        RecipeIngredient.ofVanilla("minecraft:netherrack"),
                        RecipeIngredient.ofVanilla("minecraft:blue_ice")));
    }

    /** GEO Miner display/output recipes for obtainable GEO resources. */
    private static void registerGeoRecipes(SlimefunApi api) {
        RecipeType geoMiner = api.recipes()
                .getType("slimefun:geo_miner")
                .orElseGet(() -> {
                    RecipeType type = new RecipeType("slimefun", "geo_miner");
                    api.recipes().registerType(type);
                    return type;
                });
        for (var resource : api.geo().geoMinerResources()) {
            api.recipes()
                    .register(SlimefunRecipe.ofIngredients(
                            resource.itemId(),
                            geoMiner,
                            RecipeIngredient.ofSlimefun(resource.itemId())));
        }
        // Oil pump display recipe (upstream {@link OilPump#getDisplayRecipes()}).
        api.recipes()
                .register(SlimefunRecipe.ofIngredients(
                        id("bucket_of_oil"),
                        RecipeType.MACHINE,
                        RecipeIngredient.ofVanilla("minecraft:bucket")));
    }

    private static SlimefunItemId id(String path) {
        return SlimefunItemId.parse("slimefun:" + path);
    }
}
