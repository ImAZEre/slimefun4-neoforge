package io.github.imazere.slimefun.api.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

class CollidingPieCraftTest {
    @Test
    void sharedPieGridReturnsFirstRegisteredRecipe() {
        SlimefunApi api = SlimefunApi.createDefault();
        RecipeRegistry registry = api.recipes();
        List<LogicalItemStack> grid = List.of(
                LogicalItemStack.ofVanilla("minecraft:sugar", 1),
                LogicalItemStack.ofVanilla("minecraft:apple", 1),
                LogicalItemStack.ofVanilla("minecraft:egg", 1),
                LogicalItemStack.EMPTY,
                LogicalItemStack.EMPTY,
                LogicalItemStack.EMPTY,
                LogicalItemStack.EMPTY,
                LogicalItemStack.EMPTY,
                LogicalItemStack.EMPTY);
        SlimefunItemId result = registry
                .findCrafting(RecipeType.ENHANCED_CRAFTING_TABLE, grid)
                .orElseThrow()
                .result();
        assertEquals(SlimefunItemId.parse("slimefun:christmas_apple_pie"), result);
    }
}