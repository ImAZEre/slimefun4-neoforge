package io.github.imazere.slimefun.api.altar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.recipe.RecipeIngredient;
import io.github.imazere.slimefun.api.recipe.RecipeRegistry;
import io.github.imazere.slimefun.api.recipe.RecipeType;
import io.github.imazere.slimefun.api.recipe.SlimefunRecipe;

class AncientAltarRitualTest {
    @Test
    void matchesCatalystAndPedestals() {
        RecipeRegistry recipes = new RecipeRegistry();
        SlimefunItemId result = SlimefunItemId.parse("slimefun:enchanted_item");
        SlimefunItemId catalyst = SlimefunItemId.parse("slimefun:magical_catalyst");
        recipes.register(SlimefunRecipe.ofIngredients(
                result,
                RecipeType.ANCIENT_ALTAR,
                RecipeIngredient.ofSlimefun(catalyst),
                RecipeIngredient.ofVanilla("minecraft:diamond"),
                RecipeIngredient.ofVanilla("minecraft:emerald")));

        assertTrue(AncientAltarRitual.findRecipe(
                        recipes,
                        LogicalItemStack.ofSlimefun(catalyst, 1),
                        List.of(
                                LogicalItemStack.ofVanilla("minecraft:emerald", 1),
                                LogicalItemStack.ofVanilla("minecraft:diamond", 1)))
                .isPresent());
        assertEquals(
                result,
                AncientAltarRitual.findRecipe(
                                recipes,
                                List.of(
                                        LogicalItemStack.ofSlimefun(catalyst, 1),
                                        LogicalItemStack.ofVanilla("minecraft:diamond", 1),
                                        LogicalItemStack.ofVanilla("minecraft:emerald", 1)))
                        .orElseThrow()
                        .result());
    }
}
