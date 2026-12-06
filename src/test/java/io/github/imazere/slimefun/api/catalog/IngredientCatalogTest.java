package io.github.imazere.slimefun.api.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.item.ItemRegistry;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

class IngredientCatalogTest {
    @Test
    void defaultSeedMaterializesItems() {
        IngredientCatalog catalog = IngredientCatalog.createDefaultSeed();
        assertTrue(catalog.size() >= 500, "expected full upstream SlimefunItems seed roster");
        assertTrue(catalog.byCategory(IngredientCategory.DUST).size() >= 5);
        assertTrue(catalog.byCategory(IngredientCategory.MOTOR).size() >= 1);
        assertTrue(catalog.get(SlimefunItemId.parse("slimefun:ancient_rune_air")).isPresent());
        assertTrue(catalog.get(SlimefunItemId.parse("slimefun:electro_magnet")).isPresent());
        assertTrue(catalog.get(SlimefunItemId.parse("slimefun:electromagnet")).isPresent());
        assertTrue(catalog.get(SlimefunItemId.parse("slimefun:aluminum_brass_ingot")).isPresent());
        assertTrue(catalog.get(SlimefunItemId.parse("slimefun:fluid_pump")).isPresent());

        ItemRegistry items = new ItemRegistry();
        int created = catalog.materialize(items);
        assertEquals(catalog.size(), created);
        assertTrue(items.get(SlimefunItemId.parse("slimefun:steel_ingot")).isPresent());
        assertTrue(items.get(SlimefunItemId.parse("slimefun:enhanced_crafting_table")).isPresent());
        assertEquals(0, catalog.materialize(items));
    }
}
