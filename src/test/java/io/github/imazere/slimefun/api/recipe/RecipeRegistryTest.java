package io.github.imazere.slimefun.api.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.item.SlimefunItemId;

class RecipeRegistryTest {
    @Test
    void registerRecipeStub() {
        RecipeRegistry registry = new RecipeRegistry();
        SlimefunRecipe recipe = new SlimefunRecipe(
                SlimefunItemId.parse("slimefun:output"),
                RecipeType.ENHANCED_CRAFTING_TABLE,
                List.of(SlimefunItemId.parse("slimefun:input_a"), SlimefunItemId.parse("slimefun:input_b")));

        registry.register(recipe);

        assertEquals(1, registry.size());
        assertEquals(1, registry.byType(RecipeType.ENHANCED_CRAFTING_TABLE).size());
    }

    @Test
    void freezeBlocksRegistration() {
        RecipeRegistry registry = new RecipeRegistry();
        registry.freeze();
        assertThrows(
                IllegalStateException.class,
                () -> registry.register(new SlimefunRecipe(
                        SlimefunItemId.parse("slimefun:x"),
                        RecipeType.NULL,
                        List.of())));
    }
}
