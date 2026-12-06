package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * High-traffic IngredientCatalog material / component seeds promoted to BoundItems (no use-listener
 * behaviour — inventory bridge only).
 *
 * <p>Dust and primary ingot ids mirror {@code CoreFeatureSeeds} SMELTERY recipes; motors / coils are
 * existing catalog seeds used across machine crafts.
 */
public final class CoreMaterialBindings {
    private final List<SlimefunItemId> materialIds = new ArrayList<>();

    public List<SlimefunItemId> materialIds() {
        return Collections.unmodifiableList(materialIds);
    }

    public static CoreMaterialBindings create() {
        CoreMaterialBindings pack = new CoreMaterialBindings();
        for (String path : MATERIALS) {
            pack.materialIds.add(SlimefunItemId.parse("slimefun:" + path));
        }
        return pack;
    }

    private static final List<String> MATERIALS = List.of(
            // Dusts (SMELTERY inputs + iron_dust catalog seed).
            "aluminum_dust",
            "copper_dust",
            "gold_dust",
            "iron_dust",
            "lead_dust",
            "magnesium_dust",
            "silver_dust",
            "tin_dust",
            "zinc_dust",
            // Primary smelting results / catalog ingots.
            "aluminum_ingot",
            "copper_ingot",
            "gold_4k",
            "lead_ingot",
            "magnesium_ingot",
            "silver_ingot",
            "tin_ingot",
            "zinc_ingot",
            // High-traffic components.
            "electric_motor",
            "electromagnet",
            "electro_magnet",
            "heating_coil",
            "cooling_unit",
            "ender_backpack");
}
