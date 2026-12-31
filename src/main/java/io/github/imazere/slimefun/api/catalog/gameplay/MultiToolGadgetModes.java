package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.List;
import java.util.Map;

import io.github.imazere.slimefun.api.item.SlimefunItemId;

/** Upstream {@code MultiTool} gadget mode paths (shift cycles; use dispatches gadget behaviour). */
public final class MultiToolGadgetModes {
    private static final List<String> STANDARD =
            List.of("portable_crafter", "magic_eye_of_ender", "staff_elemental_wind", "grappling_hook");

    private static final List<String> CARBONADO =
            List.of(
                    "portable_crafter",
                    "magic_eye_of_ender",
                    "staff_elemental_wind",
                    "grappling_hook",
                    "gold_pan",
                    "nether_gold_pan");

    private static final Map<SlimefunItemId, List<String>> MODES_BY_TOOL = Map.ofEntries(
            Map.entry(id("duralumin_multi_tool"), STANDARD),
            Map.entry(id("solder_multi_tool"), STANDARD),
            Map.entry(id("billon_multi_tool"), STANDARD),
            Map.entry(id("steel_multi_tool"), STANDARD),
            Map.entry(id("damascus_steel_multi_tool"), STANDARD),
            Map.entry(id("reinforced_alloy_multi_tool"), STANDARD),
            Map.entry(id("carbonado_multi_tool"), CARBONADO));

    private MultiToolGadgetModes() {}

    public static List<String> modes(SlimefunItemId multiToolId) {
        return MODES_BY_TOOL.getOrDefault(multiToolId, STANDARD);
    }

    public static String modeAt(SlimefunItemId multiToolId, int index) {
        List<String> modes = modes(multiToolId);
        if (modes.isEmpty()) {
            return "portable_crafter";
        }
        int i = Math.floorMod(index, modes.size());
        return modes.get(i);
    }

    private static SlimefunItemId id(String path) {
        return SlimefunItemId.parse("slimefun:" + path);
    }
}