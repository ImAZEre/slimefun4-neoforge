package io.github.imazere.slimefun.api.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.recipe.RecipeType;

class CoreFeatureSeedsTest {
    @Test
    void applyRegistersResearchesRecipeFamiliesAndSmelteryHooks() {
        SlimefunApi api = SlimefunApi.createDefault();

        assertTrue(api.guide().researches().size() >= 250);
        assertTrue(api.guide().researches().get(SlimefunItemId.parse("slimefun:capacitors")).isPresent());
        assertTrue(api.guide().itemGroups().get(SlimefunItemId.parse("slimefun:guide_ingredients")).isPresent());

        assertTrue(api.recipes().getType("slimefun:freezer").isPresent());
        assertTrue(api.recipes().getType("slimefun:multiblock").isPresent());
        assertTrue(api.recipes().getType(RecipeType.SMELTERY.id()).isPresent());

        long smeltery = api.recipes().byType(RecipeType.SMELTERY).stream()
                .filter(r -> r.result().path().endsWith("_ingot") || r.result().path().equals("gold_4k"))
                .count();
        assertTrue(smeltery >= 7, "expected dust→ingot smeltery hooks from upstream ItemSetup");
        assertTrue(
                api.recipes().byType(RecipeType.SMELTERY).stream()
                        .anyMatch(r -> r.result().equals(SlimefunItemId.parse("slimefun:aluminum_ingot"))));
        assertTrue(api.recipes().size() >= 400, "upstream recipe graph should dominate seed samples");
    }
}
