package io.github.imazere.slimefun.api.catalog.gameplay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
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

class MultiblockInventoryCraftTest {
    @Test
    void craftsFromDispenserOfferWhenHeldEmpty() {
        RecipeRegistry recipes = new RecipeRegistry();
        RecipeType compressor = new RecipeType("slimefun", "compressor");
        recipes.registerType(compressor);
        SlimefunItemId carbon = SlimefunItemId.parse("slimefun:carbon");
        recipes.register(SlimefunRecipe.ofIngredients(
                carbon, compressor, RecipeIngredient.ofVanilla("minecraft:coal", 4)));

        List<LogicalItemStack> offer = List.of(LogicalItemStack.ofVanilla("minecraft:coal", 4));
        Optional<MultiblockInteraction.CraftOutcome> outcome =
                MultiblockCraftLogic.craftFromOffered(recipes, compressor, offer);
        assertTrue(outcome.isPresent());
        assertTrue(outcome.get().fromInventory());
        assertEquals(carbon, outcome.get().result());

        SlimefunItemId origin = Synced.origin();
        MultiblockDefinition definition = MultiblockDefinition.builder(origin)
                .pattern(MultiblockPattern.builder()
                        .origin(StructureBlockMatcher.slimefun(origin))
                        .at(0, -1, 0, StructureBlockMatcher.vanilla("minecraft:dispenser"))
                        .build())
                .handler(MultiblockCraftLogic.handler(recipes, compressor))
                .build();
        MatchedMultiblock matched =
                new MatchedMultiblock(definition, 0, 64, 0, StructureFacing.NORTH);
        MultiblockInteraction interaction =
                new MultiblockInteraction(matched, UUID.randomUUID(), "tester", true, null, 0);
        interaction.setInventoryOffer(offer);
        assertTrue(definition.handler().onInteract(interaction));
        assertTrue(interaction.craftOutcome().isPresent());
    }

    private static final class Synced {
        private static SlimefunItemId origin() {
            return SlimefunItemId.parse("slimefun:compressor");
        }
    }
}
