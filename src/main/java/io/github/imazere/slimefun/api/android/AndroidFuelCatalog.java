package io.github.imazere.slimefun.api.android;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;

import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Upstream {@code ProgrammableAndroid#registerDefaultFuelTypes} fuel tick values.
 */
public final class AndroidFuelCatalog {
    private static final Map<String, Integer> SOLID = new LinkedHashMap<>();
    private static final Map<String, Integer> LIQUID = new LinkedHashMap<>();
    private static final Map<String, Integer> NUCLEAR = new LinkedHashMap<>();

    static {
        SOLID.put("minecraft:coal_block", 80);
        SOLID.put("minecraft:blaze_rod", 45);
        SOLID.put("minecraft:dried_kelp_block", 70);
        SOLID.put("minecraft:coal", 8);
        SOLID.put("minecraft:charcoal", 8);
        SOLID.put("minecraft:bamboo", 1);
        for (String wood : new String[] {
            "oak", "spruce", "birch", "jungle", "acacia", "dark_oak", "mangrove", "cherry", "pale_oak"
        }) {
            SOLID.put("minecraft:" + wood + "_log", 2);
            SOLID.put("minecraft:" + wood + "_wood", 2);
            SOLID.put("minecraft:stripped_" + wood + "_log", 2);
            SOLID.put("minecraft:stripped_" + wood + "_wood", 2);
            SOLID.put("minecraft:" + wood + "_planks", 1);
        }
        SOLID.put("minecraft:crimson_stem", 2);
        SOLID.put("minecraft:warped_stem", 2);
        SOLID.put("minecraft:stripped_crimson_stem", 2);
        SOLID.put("minecraft:stripped_warped_stem", 2);
        SOLID.put("minecraft:crimson_hyphae", 2);
        SOLID.put("minecraft:warped_hyphae", 2);
        SOLID.put("minecraft:stripped_crimson_hyphae", 2);
        SOLID.put("minecraft:stripped_warped_hyphae", 2);
        SOLID.put("minecraft:crimson_planks", 1);
        SOLID.put("minecraft:warped_planks", 1);

        LIQUID.put("minecraft:lava_bucket", 100);
        LIQUID.put("slimefun:oil_bucket", 200);
        LIQUID.put("slimefun:bucket_of_oil", 200);
        LIQUID.put("slimefun:bucket_of_fuel", 500);
        LIQUID.put("slimefun:fuel_bucket", 500);

        NUCLEAR.put("slimefun:uranium", 2500);
        NUCLEAR.put("slimefun:neptunium", 1200);
        NUCLEAR.put("slimefun:boosted_uranium", 3000);
    }

    private AndroidFuelCatalog() {}

    public static OptionalInt ticksFor(AndroidFuelSource source, LogicalItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return OptionalInt.empty();
        }
        Map<String, Integer> table =
                switch (source) {
                    case SOLID -> SOLID;
                    case LIQUID -> LIQUID;
                    case NUCLEAR -> NUCLEAR;
                };
        Optional<String> key = identityKey(stack);
        if (key.isEmpty()) {
            return OptionalInt.empty();
        }
        Integer ticks = table.get(key.get());
        if (ticks != null) {
            return OptionalInt.of(ticks);
        }
        // Heuristic for unlisted wood products (solid only).
        if (source == AndroidFuelSource.SOLID) {
            String id = key.get();
            if (id.endsWith("_log") || id.endsWith("_wood") || id.endsWith("_stem") || id.endsWith("_hyphae")) {
                return OptionalInt.of(2);
            }
            if (id.endsWith("_planks")) {
                return OptionalInt.of(1);
            }
        }
        return OptionalInt.empty();
    }

    public static boolean isLiquidFuel(LogicalItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        return identityKey(stack).map(LIQUID::containsKey).orElse(false);
    }

    private static Optional<String> identityKey(LogicalItemStack stack) {
        Optional<SlimefunItemId> sf = stack.slimefunId();
        if (sf.isPresent()) {
            return Optional.of(sf.get().toString().toLowerCase(Locale.ROOT));
        }
        return stack.vanillaItemId().map(id -> id.toLowerCase(Locale.ROOT));
    }
}
