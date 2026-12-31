package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.List;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.inventory.BlockMenuPreset;
import io.github.imazere.slimefun.api.inventory.MenuSlotRole;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Registers 3-row I/O {@link BlockMenuPreset}s for bound core electric machines and generators.
 */
public final class CoreMachineMenus {
    private CoreMachineMenus() {}

    public static int register(SlimefunApi api) {
        int count = 0;
        for (String path : PROCESSORS) {
            registerIo(api, path, title(path));
            count++;
        }
        for (String path : GENERATORS) {
            registerIo(api, path, title(path));
            count++;
        }
        for (String path : CARGO) {
            registerIo(api, path, title(path));
            count++;
        }
        for (String path : FURNACES) {
            registerFurnace(api, path, title(path));
            count++;
        }
        for (String path : ANDROIDS) {
            registerIo(api, path, title(path));
            count++;
        }
        for (String path : GPS_MACHINES) {
            registerIo(api, path, title(path));
            count++;
        }
        for (String path : AUTO_CRAFTERS) {
            registerAutoCrafter(api, path, title(path));
            count++;
        }
        return count;
    }

    private static void registerAutoCrafter(SlimefunApi api, String path, String title) {
        SlimefunItemId id = SlimefunItemId.parse("slimefun:" + path);
        registerPresetIfAbsent(
                api,
                BlockMenuPreset.builder(id)
                        .title(title)
                        .rows(6)
                        .inputSlots(10, 11, 12, 19, 20, 21, 28, 29, 30)
                        .outputSlots(14)
                        .build());
    }

    private static void registerIo(SlimefunApi api, String path, String title) {
        SlimefunItemId id = SlimefunItemId.parse("slimefun:" + path);
        registerPresetIfAbsent(
                api,
                BlockMenuPreset.builder(id)
                        .title(title)
                        .rows(3)
                        .inputSlots(10, 11, 12)
                        .outputSlots(14, 15, 16)
                        .slot(13, MenuSlotRole.DECORATION)
                        .build());
    }

    /** Slot 10 = smelt input, 11 = fuel, 12 = decoration, 14 = result (mirrors EnhancedFurnaceLogic). */
    private static void registerFurnace(SlimefunApi api, String path, String title) {
        SlimefunItemId id = SlimefunItemId.parse("slimefun:" + path);
        registerPresetIfAbsent(
                api,
                BlockMenuPreset.builder(id)
                        .title(title)
                        .rows(3)
                        .inputSlots(10, 11)
                        .outputSlots(14)
                        .slot(12, MenuSlotRole.DECORATION)
                        .slot(13, MenuSlotRole.DECORATION)
                        .build());
    }

    private static void registerPresetIfAbsent(SlimefunApi api, BlockMenuPreset preset) {
        if (api.menus().hasPreset(preset.itemId())) {
            return;
        }
        api.menus().registerPreset(preset);
    }

    private static String title(String path) {
        String[] parts = path.split("_");
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            if (part.isEmpty()) {
                continue;
            }
            if (!sb.isEmpty()) {
                sb.append(' ');
            }
            sb.append(Character.toUpperCase(part.charAt(0)));
            if (part.length() > 1) {
                sb.append(part.substring(1));
            }
        }
        return sb.toString();
    }

    private static final List<String> PROCESSORS = List.of(
            "electric_furnace",
            "electric_furnace_2",
            "electric_furnace_3",
            "electric_ore_grinder",
            "electric_ore_grinder_2",
            "electric_ore_grinder_3",
            "electric_smeltery",
            "electric_smeltery_2",
            "electric_gold_pan",
            "electric_gold_pan_2",
            "electric_gold_pan_3",
            "electric_dust_washer",
            "electric_dust_washer_2",
            "electric_dust_washer_3",
            "electric_ingot_factory",
            "electric_ingot_factory_2",
            "electric_ingot_factory_3",
            "electric_ingot_pulverizer",
            "auto_enchanter",
            "auto_enchanter_2",
            "auto_drier",
            "auto_brewer",
            "charging_bench",
            "electrified_crucible",
            "electrified_crucible_2",
            "electrified_crucible_3",
            "heated_pressure_chamber",
            "heated_pressure_chamber_2",
            "electric_press",
            "electric_press_2",
            "auto_disenchanter",
            "auto_disenchanter_2",
            "auto_anvil",
            "auto_anvil_2",
            "book_binder",
            "oil_pump",
            "geo_miner",
            "refinery",
            "food_fabricator",
            "food_fabricator_2",
            "food_composter",
            "food_composter_2",
            "freezer",
            "freezer_2",
            "freezer_3",
            "carbon_press",
            "carbon_press_2",
            "carbon_press_3",
            "produce_collector",
            "xp_collector",
            "fluid_pump",
            "auto_breeder",
            "animal_growth_accelerator",
            "tree_growth_accelerator",
            "crop_growth_accelerator",
            "crop_growth_accelerator_2",
            "iron_golem_assembler",
            "wither_assembler",
            "gps_transmitter",
            "gps_transmitter_2",
            "gps_transmitter_3",
            "gps_transmitter_4");

    private static final List<String> GENERATORS = List.of(
            "coal_generator",
            "coal_generator_2",
            "lava_generator",
            "lava_generator_2",
            "bio_reactor",
            "combustion_reactor",
            "magnesium_generator",
            "solar_generator",
            "solar_generator_2",
            "solar_generator_3",
            "solar_generator_4",
            "nuclear_reactor",
            "netherstar_reactor");

    private static final List<String> CARGO = List.of(
            "cargo_manager",
            "cargo_node",
            "cargo_node_input",
            "cargo_node_output",
            "cargo_node_output_advanced",
            "reactor_access_port",
            "trash_can_block",
            "android_interface_items",
            "android_interface_fuel",
            "block_placer",
            "output_chest",
            "infused_hopper");

    private static final List<String> FURNACES = List.of(
            "enhanced_furnace",
            "enhanced_furnace_2",
            "enhanced_furnace_3",
            "enhanced_furnace_4",
            "enhanced_furnace_5",
            "enhanced_furnace_6",
            "enhanced_furnace_7",
            "enhanced_furnace_8",
            "enhanced_furnace_9",
            "enhanced_furnace_10",
            "enhanced_furnace_11",
            "reinforced_furnace",
            "carbonado_edged_furnace");

    private static final List<String> ANDROIDS = List.of(
            "programmable_android",
            "programmable_android_farmer",
            "programmable_android_butcher",
            "programmable_android_fisherman",
            "programmable_android_miner",
            "programmable_android_woodcutter",
            "programmable_android_2",
            "programmable_android_2_butcher",
            "programmable_android_2_farmer",
            "programmable_android_2_fisherman",
            "programmable_android_3",
            "programmable_android_3_butcher",
            "programmable_android_3_fisherman");

    private static final List<String> GPS_MACHINES = List.of("gps_control_panel");

    private static final List<String> AUTO_CRAFTERS =
            List.of("vanilla_auto_crafter", "enhanced_auto_crafter", "armor_auto_crafter");
}
