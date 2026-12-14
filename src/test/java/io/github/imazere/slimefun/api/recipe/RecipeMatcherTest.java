package io.github.imazere.slimefun.api.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

class RecipeMatcherTest {
    @Test
    void matchesVanillaAndSlimefunShapeless() {
        SlimefunItemId dust = SlimefunItemId.parse("slimefun:bridge_dust");
        SlimefunItemId marker = SlimefunItemId.parse("slimefun:bridge_marker");
        SlimefunRecipe recipe = SlimefunRecipe.ofIngredients(
                marker,
                RecipeType.ENHANCED_CRAFTING_TABLE,
                RecipeIngredient.ofVanilla("minecraft:cobblestone"),
                RecipeIngredient.ofSlimefun(dust));

        List<LogicalItemStack> offered = List.of(
                LogicalItemStack.ofSlimefun(dust, 1),
                LogicalItemStack.ofVanilla("minecraft:cobblestone", 1));
        assertTrue(RecipeMatcher.matchesShapeless(recipe, offered));

        assertFalse(RecipeMatcher.matchesShapeless(
                recipe, List.of(LogicalItemStack.ofVanilla("minecraft:cobblestone", 1))));
    }

    @Test
    void eitherIngredientAcceptsVanillaOrSlimefun() {
        SlimefunItemId cobble1 = SlimefunItemId.parse("slimefun:cobble_1");
        SlimefunItemId out = SlimefunItemId.parse("slimefun:cobble_2");
        SlimefunRecipe recipe = SlimefunRecipe.ofIngredients(
                out,
                RecipeType.MACHINE,
                RecipeIngredient.either(cobble1, "minecraft:cobblestone"));

        assertTrue(RecipeMatcher.matchesShapeless(
                recipe, List.of(LogicalItemStack.ofVanilla("minecraft:cobblestone", 1))));
        assertTrue(RecipeMatcher.matchesShapeless(
                recipe, List.of(LogicalItemStack.ofSlimefun(cobble1, 1))));
        assertFalse(RecipeMatcher.matchesShapeless(
                recipe, List.of(LogicalItemStack.ofVanilla("minecraft:stone", 1))));
    }

    @Test
    void registryFindShapeless() {
        RecipeRegistry registry = new RecipeRegistry();
        SlimefunItemId dust = SlimefunItemId.parse("slimefun:bridge_dust");
        SlimefunItemId marker = SlimefunItemId.parse("slimefun:bridge_marker");
        SlimefunRecipe recipe = SlimefunRecipe.ofIngredients(
                marker,
                RecipeType.GRIND_STONE,
                RecipeIngredient.ofVanilla("minecraft:cobblestone", 2),
                RecipeIngredient.ofSlimefun(dust));
        registry.register(recipe);

        Optional<SlimefunRecipe> found = registry.findShapeless(
                RecipeType.GRIND_STONE,
                List.of(
                        LogicalItemStack.ofVanilla("minecraft:cobblestone", 2),
                        LogicalItemStack.ofSlimefun(dust, 1)));
        assertTrue(found.isPresent());
        assertEquals(marker, found.get().result());
    }

    @Test
    void emptySlotMatchesShapedGrid() {
        SlimefunItemId out = SlimefunItemId.parse("slimefun:shaped_out");
        SlimefunItemId ing = SlimefunItemId.parse("slimefun:shaped_in");
        SlimefunRecipe recipe = SlimefunRecipe.ofIngredients(
                out,
                RecipeType.ENHANCED_CRAFTING_TABLE,
                RecipeIngredient.EMPTY_SLOT,
                RecipeIngredient.ofSlimefun(ing),
                RecipeIngredient.EMPTY_SLOT,
                RecipeIngredient.ofSlimefun(ing),
                RecipeIngredient.EMPTY_SLOT,
                RecipeIngredient.ofSlimefun(ing),
                RecipeIngredient.EMPTY_SLOT,
                RecipeIngredient.EMPTY_SLOT,
                RecipeIngredient.EMPTY_SLOT);

        List<LogicalItemStack> grid = List.of(
                LogicalItemStack.EMPTY,
                LogicalItemStack.ofSlimefun(ing, 1),
                LogicalItemStack.EMPTY,
                LogicalItemStack.ofSlimefun(ing, 1),
                LogicalItemStack.EMPTY,
                LogicalItemStack.ofSlimefun(ing, 1),
                LogicalItemStack.EMPTY,
                LogicalItemStack.EMPTY,
                LogicalItemStack.EMPTY);
        assertTrue(RecipeMatcher.matchesShaped(recipe, grid));
        assertFalse(RecipeMatcher.matchesShapeless(recipe, grid));
    }

    @Test
    void registryFindCraftingPrefersShapedGridThenShapeless() {
        RecipeRegistry registry = new RecipeRegistry();
        SlimefunItemId shapedOut = SlimefunItemId.parse("slimefun:grid_out");
        SlimefunItemId shapelessOut = SlimefunItemId.parse("slimefun:bag_out");
        SlimefunItemId ing = SlimefunItemId.parse("slimefun:grid_in");
        SlimefunRecipe shaped = SlimefunRecipe.ofIngredients(
                shapedOut,
                RecipeType.ENHANCED_CRAFTING_TABLE,
                RecipeIngredient.EMPTY_SLOT,
                RecipeIngredient.ofSlimefun(ing),
                RecipeIngredient.EMPTY_SLOT,
                RecipeIngredient.EMPTY_SLOT,
                RecipeIngredient.EMPTY_SLOT,
                RecipeIngredient.EMPTY_SLOT,
                RecipeIngredient.EMPTY_SLOT,
                RecipeIngredient.EMPTY_SLOT,
                RecipeIngredient.EMPTY_SLOT);
        registry.register(shaped);
        registry.register(SlimefunRecipe.ofIngredients(
                shapelessOut, RecipeType.ENHANCED_CRAFTING_TABLE, RecipeIngredient.ofSlimefun(ing)));

        List<LogicalItemStack> grid = List.of(
                LogicalItemStack.ofSlimefun(ing, 1),
                LogicalItemStack.EMPTY,
                LogicalItemStack.EMPTY,
                LogicalItemStack.EMPTY,
                LogicalItemStack.EMPTY,
                LogicalItemStack.EMPTY,
                LogicalItemStack.EMPTY,
                LogicalItemStack.EMPTY,
                LogicalItemStack.EMPTY);

        assertEquals(shapelessOut, registry.findCrafting(RecipeType.ENHANCED_CRAFTING_TABLE, grid).orElseThrow().result());

        RecipeRegistry shapedOnly = new RecipeRegistry();
        shapedOnly.register(shaped);
        List<LogicalItemStack> onlyShaped = List.of(
                LogicalItemStack.EMPTY,
                LogicalItemStack.ofSlimefun(ing, 1),
                LogicalItemStack.EMPTY,
                LogicalItemStack.EMPTY,
                LogicalItemStack.EMPTY,
                LogicalItemStack.EMPTY,
                LogicalItemStack.EMPTY,
                LogicalItemStack.EMPTY,
                LogicalItemStack.EMPTY);
        assertEquals(
                shapedOut,
                shapedOnly
                        .findCrafting(RecipeType.ENHANCED_CRAFTING_TABLE, onlyShaped)
                        .orElseThrow()
                        .result());
    }

    @Test
    void registryFindCraftingOrderedAltarRgbBeatsShapelessCollision() {
        RecipeRegistry registry = new RecipeRegistry();
        SlimefunItemId red = SlimefunItemId.parse("slimefun:chest_red");
        SlimefunItemId green = SlimefunItemId.parse("slimefun:chest_green");
        SlimefunItemId blue = SlimefunItemId.parse("slimefun:chest_blue");
        SlimefunItemId sameMultiset = SlimefunItemId.parse("slimefun:chest_perm");
        SlimefunRecipe ordered = SlimefunRecipe.ofIngredients(
                red,
                RecipeType.ANCIENT_ALTAR,
                RecipeIngredient.ofVanilla("minecraft:red_wool"),
                RecipeIngredient.ofVanilla("minecraft:green_wool"),
                RecipeIngredient.ofVanilla("minecraft:blue_wool"),
                RecipeIngredient.ofVanilla("minecraft:obsidian"),
                RecipeIngredient.ofVanilla("minecraft:chest"),
                RecipeIngredient.ofVanilla("minecraft:obsidian"),
                RecipeIngredient.ofVanilla("minecraft:ender_pearl"),
                RecipeIngredient.ofVanilla("minecraft:obsidian"),
                RecipeIngredient.ofVanilla("minecraft:ender_pearl"));
        registry.register(ordered);
        registry.register(SlimefunRecipe.ofIngredients(
                sameMultiset,
                RecipeType.ANCIENT_ALTAR,
                RecipeIngredient.ofVanilla("minecraft:red_wool"),
                RecipeIngredient.ofVanilla("minecraft:blue_wool"),
                RecipeIngredient.ofVanilla("minecraft:green_wool"),
                RecipeIngredient.ofVanilla("minecraft:obsidian"),
                RecipeIngredient.ofVanilla("minecraft:chest"),
                RecipeIngredient.ofVanilla("minecraft:obsidian"),
                RecipeIngredient.ofVanilla("minecraft:ender_pearl"),
                RecipeIngredient.ofVanilla("minecraft:obsidian"),
                RecipeIngredient.ofVanilla("minecraft:ender_pearl")));

        List<LogicalItemStack> grid = List.of(
                LogicalItemStack.ofVanilla("minecraft:red_wool", 1),
                LogicalItemStack.ofVanilla("minecraft:green_wool", 1),
                LogicalItemStack.ofVanilla("minecraft:blue_wool", 1),
                LogicalItemStack.ofVanilla("minecraft:obsidian", 1),
                LogicalItemStack.ofVanilla("minecraft:chest", 1),
                LogicalItemStack.ofVanilla("minecraft:obsidian", 1),
                LogicalItemStack.ofVanilla("minecraft:ender_pearl", 1),
                LogicalItemStack.ofVanilla("minecraft:obsidian", 1),
                LogicalItemStack.ofVanilla("minecraft:ender_pearl", 1));
        assertEquals(red, registry.findCrafting(RecipeType.ANCIENT_ALTAR, grid).orElseThrow().result());
    }

    @Test
    void legacySlimefunIdConstructorStillWorks() {
        SlimefunRecipe recipe = new SlimefunRecipe(
                SlimefunItemId.parse("slimefun:out"),
                RecipeType.NULL,
                List.of(SlimefunItemId.parse("slimefun:in")));
        assertEquals(1, recipe.ingredients().size());
        assertTrue(RecipeMatcher.matchesShapeless(
                recipe, List.of(LogicalItemStack.ofSlimefun(SlimefunItemId.parse("slimefun:in"), 1))));
    }
}
