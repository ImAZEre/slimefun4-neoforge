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
        assertTrue(catalog.size() >= 20);
        assertTrue(catalog.byCategory(IngredientCategory.DUST).size() >= 5);
        assertTrue(catalog.byCategory(IngredientCategory.MOTOR).size() >= 1);

        ItemRegistry items = new ItemRegistry();
        int created = catalog.materialize(items);
        assertEquals(catalog.size(), created);
        assertTrue(items.get(SlimefunItemId.parse("slimefun:steel_ingot")).isPresent());
        assertEquals(0, catalog.materialize(items));
    }
}
