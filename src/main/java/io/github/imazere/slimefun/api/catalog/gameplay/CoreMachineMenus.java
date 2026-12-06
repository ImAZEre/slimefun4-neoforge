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
        return count;
    }

    private static void registerIo(SlimefunApi api, String path, String title) {
        SlimefunItemId id = SlimefunItemId.parse("slimefun:" + path);
        api.menus()
                .registerPreset(BlockMenuPreset.builder(id)
                        .title(title)
                        .rows(3)
                        .inputSlots(10, 11, 12)
                        .outputSlots(14, 15, 16)
                        .slot(13, MenuSlotRole.DECORATION)
                        .build());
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
            "auto_brewer");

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
            "solar_generator_4");
}
