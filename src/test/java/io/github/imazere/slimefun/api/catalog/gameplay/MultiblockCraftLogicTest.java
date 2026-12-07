package io.github.imazere.slimefun.api.catalog.gameplay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.multiblock.MatchedMultiblock;
import io.github.imazere.slimefun.api.multiblock.MultiblockDefinition;
import io.github.imazere.slimefun.api.multiblock.MultiblockInteraction;
import io.github.imazere.slimefun.api.multiblock.MultiblockPattern;
import io.github.imazere.slimefun.api.multiblock.StructureBlockMatcher;
import io.github.imazere.slimefun.api.multiblock.StructureFacing;
import io.github.imazere.slimefun.api.recipe.RecipeIngredient;
import io.github.imazere.slimefun.api.recipe.RecipeRegistry;
import io.github.imazere.slimefun.api.recipe.RecipeType;
import io.github.imazere.slimefun.api.recipe.SlimefunRecipe;

class MultiblockCraftLogicTest {
    @Test
    void craftsHeldDustIntoIngot() {
        RecipeRegistry recipes = new RecipeRegistry();
        SlimefunItemId dust = SlimefunItemId.parse("slimefun:aluminum_dust");
        SlimefunItemId ingot = SlimefunItemId.parse("slimefun:aluminum_ingot");
        recipes.register(SlimefunRecipe.ofIngredients(
                ingot, RecipeType.SMELTERY, RecipeIngredient.ofSlimefun(dust)));

        Optional<MultiblockInteraction.CraftOutcome> outcome =
                MultiblockCraftLogic.craftFromHeld(recipes, RecipeType.SMELTERY, dust, 3);
        assertTrue(outcome.isPresent());
        assertEquals(ingot, outcome.get().result());
        assertEquals(1, outcome.get().consumeHeld());
        assertEquals(1, outcome.get().resultCount());
    }

    @Test
    void failsWhenHeldCountTooLow() {
        RecipeRegistry recipes = new RecipeRegistry();
        SlimefunItemId dust = SlimefunItemId.parse("slimefun:copper_dust");
        SlimefunItemId ingot = SlimefunItemId.parse("slimefun:copper_ingot");
        recipes.register(SlimefunRecipe.ofIngredients(
                ingot, RecipeType.SMELTERY, RecipeIngredient.ofSlimefun(dust, 2)));

        assertTrue(MultiblockCraftLogic.craftFromHeld(recipes, RecipeType.SMELTERY, dust, 1).isEmpty());
    }

    @Test
    void handlerRecordsOutcomeOnInteraction() {
        RecipeRegistry recipes = new RecipeRegistry();
        SlimefunItemId dust = SlimefunItemId.parse("slimefun:tin_dust");
        SlimefunItemId ingot = SlimefunItemId.parse("slimefun:tin_ingot");
        recipes.register(SlimefunRecipe.ofIngredients(
                ingot, RecipeType.SMELTERY, RecipeIngredient.ofSlimefun(dust)));

        SlimefunItemId origin = SlimefunItemId.parse("slimefun:smeltery");
        MultiblockDefinition definition = MultiblockDefinition.builder(origin)
                .pattern(MultiblockPattern.builder()
                        .origin(StructureBlockMatcher.slimefun(origin))
                        .at(0, -1, 0, StructureBlockMatcher.vanilla("minecraft:nether_bricks"))
                        .build())
                .handler(MultiblockCraftLogic.handler(recipes, RecipeType.SMELTERY))
                .build();
        MatchedMultiblock matched =
                new MatchedMultiblock(definition, 0, 64, 0, StructureFacing.NORTH);
        MultiblockInteraction interaction = new MultiblockInteraction(
                matched, UUID.randomUUID(), "tester", true, dust, 4);

        assertTrue(definition.handler().onInteract(interaction));
        assertTrue(interaction.craftOutcome().isPresent());
        assertEquals(ingot, interaction.craftOutcome().orElseThrow().result());
    }

    @Test
    void handlerRejectsWrongFamily() {
        RecipeRegistry recipes = new RecipeRegistry();
        SlimefunItemId dust = SlimefunItemId.parse("slimefun:zinc_dust");
        recipes.register(SlimefunRecipe.ofIngredients(
                SlimefunItemId.parse("slimefun:zinc_ingot"),
                RecipeType.SMELTERY,
                RecipeIngredient.ofSlimefun(dust)));

        SlimefunItemId origin = SlimefunItemId.parse("slimefun:grind_stone");
        MultiblockDefinition definition = MultiblockDefinition.builder(origin)
                .pattern(MultiblockPattern.builder()
                        .origin(StructureBlockMatcher.slimefun(origin))
                        .at(0, -1, 0, StructureBlockMatcher.vanilla("minecraft:dispenser"))
                        .build())
                .handler(MultiblockCraftLogic.handler(recipes, RecipeType.GRIND_STONE))
                .build();
        MatchedMultiblock matched =
                new MatchedMultiblock(definition, 1, 1, 1, StructureFacing.NORTH);
        MultiblockInteraction interaction = new MultiblockInteraction(
                matched, UUID.randomUUID(), "tester", true, dust, 1);
        assertFalse(definition.handler().onInteract(interaction));
        assertTrue(interaction.craftOutcome().isEmpty());
    }
}
