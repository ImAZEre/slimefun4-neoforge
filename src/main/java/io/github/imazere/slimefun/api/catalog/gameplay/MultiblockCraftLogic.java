package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.multiblock.MultiblockHandler;
import io.github.imazere.slimefun.api.multiblock.MultiblockInteraction;
import io.github.imazere.slimefun.api.recipe.RecipeRegistry;
import io.github.imazere.slimefun.api.recipe.RecipeType;
import io.github.imazere.slimefun.api.recipe.SlimefunRecipe;

/**
 * Multiblock interact crafting: matches the held Slimefun stack against a recipe family and records
 * a craft outcome on the {@link MultiblockInteraction} for the bridge to apply to the player.
 */
public final class MultiblockCraftLogic {
    private MultiblockCraftLogic() {}

    /**
     * Finds a shapeless recipe of {@code type} that consumes the held item (count must satisfy the
     * ingredient) and produces one result stack.
     */
    public static Optional<MultiblockInteraction.CraftOutcome> craftFromHeld(
            RecipeRegistry recipes, RecipeType type, SlimefunItemId held, int heldCount) {
        Objects.requireNonNull(recipes, "recipes");
        Objects.requireNonNull(type, "type");
        if (held == null || heldCount <= 0) {
            return Optional.empty();
        }
        LogicalItemStack offered = LogicalItemStack.ofSlimefun(held, heldCount);
        Optional<SlimefunRecipe> recipe = recipes.findShapeless(type, List.of(offered));
        if (recipe.isEmpty()) {
            return Optional.empty();
        }
        int consume = recipe.get().ingredients().stream().mapToInt(i -> i.count()).sum();
        if (consume <= 0 || consume > heldCount) {
            return Optional.empty();
        }
        return Optional.of(new MultiblockInteraction.CraftOutcome(recipe.get().result(), consume, 1));
    }

    /** Handler that crafts from the held Slimefun item into {@link MultiblockInteraction}. */
    public static MultiblockHandler handler(RecipeRegistry recipes, RecipeType type) {
        Objects.requireNonNull(recipes, "recipes");
        Objects.requireNonNull(type, "type");
        return interaction -> tryApply(recipes, type, interaction);
    }

    public static boolean tryApply(
            RecipeRegistry recipes, RecipeType type, MultiblockInteraction interaction) {
        Objects.requireNonNull(interaction, "interaction");
        Optional<SlimefunItemId> held = interaction.heldItemId();
        if (held.isEmpty()) {
            return false;
        }
        Optional<MultiblockInteraction.CraftOutcome> outcome =
                craftFromHeld(recipes, type, held.get(), interaction.heldCount());
        if (outcome.isEmpty()) {
            return false;
        }
        interaction.acceptCraft(outcome.get());
        return true;
    }
}
