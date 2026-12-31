package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.multiblock.MultiblockHandler;
import io.github.imazere.slimefun.api.multiblock.MultiblockInteraction;
import io.github.imazere.slimefun.api.recipe.RecipeIngredient;
import io.github.imazere.slimefun.api.recipe.RecipeMatcher;
import io.github.imazere.slimefun.api.recipe.RecipeRegistry;
import io.github.imazere.slimefun.api.recipe.RecipeType;
import io.github.imazere.slimefun.api.recipe.SlimefunRecipe;

/**
 * Multiblock interact crafting: matches the held Slimefun stack (or a dispenser inventory offer)
 * against a recipe family and records a craft outcome on the {@link MultiblockInteraction}.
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
        int consume = recipe.get().ingredients().stream().mapToInt(RecipeIngredient::count).sum();
        if (consume <= 0 || consume > heldCount) {
            return Optional.empty();
        }
        return Optional.of(new MultiblockInteraction.CraftOutcome(recipe.get().result(), consume, 1));
    }

    /**
     * Matches all non-empty offered stacks (e.g. dispenser contents) against a shapeless recipe and
     * returns consumptions for the bridge to remove from that inventory.
     */
    public static Optional<MultiblockInteraction.CraftOutcome> craftFromOffered(
            RecipeRegistry recipes, RecipeType type, List<LogicalItemStack> offered) {
        Objects.requireNonNull(recipes, "recipes");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(offered, "offered");
        if (type.equals(RecipeType.ANCIENT_ALTAR)
                && offered.size() == 9
                && offered.stream().noneMatch(stack -> stack == null)) {
            Optional<SlimefunRecipe> shaped =
                    RecipeMatcher.findCrafting(recipes.recipes(), RecipeType.ANCIENT_ALTAR, offered);
            if (shaped.isPresent()) {
                List<LogicalItemStack> consumptions = new ArrayList<>();
                for (RecipeIngredient ingredient : shaped.get().ingredients()) {
                    if (!ingredient.isEmptySlot()) {
                        consumptions.add(ingredient.required());
                    }
                }
                return Optional.of(new MultiblockInteraction.CraftOutcome(
                        shaped.get().result(), 0, 1, consumptions));
            }
        }
        List<LogicalItemStack> nonEmpty = new ArrayList<>();
        for (LogicalItemStack stack : offered) {
            if (stack != null && !stack.isEmpty()) {
                nonEmpty.add(stack);
            }
        }
        if (nonEmpty.isEmpty()) {
            return Optional.empty();
        }
        Optional<SlimefunRecipe> recipe = recipes.findShapeless(type, nonEmpty);
        if (recipe.isEmpty()) {
            return Optional.empty();
        }
        List<LogicalItemStack> consumptions = new ArrayList<>();
        for (RecipeIngredient ingredient : recipe.get().ingredients()) {
            consumptions.add(ingredient.required());
        }
        return Optional.of(new MultiblockInteraction.CraftOutcome(
                recipe.get().result(), 0, 1, consumptions));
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
        if (held.isPresent()) {
            Optional<MultiblockInteraction.CraftOutcome> outcome =
                    craftFromHeld(recipes, type, held.get(), interaction.heldCount());
            if (outcome.isPresent()) {
                interaction.acceptCraft(outcome.get());
                return true;
            }
        }
        Optional<MultiblockInteraction.CraftOutcome> fromInv =
                craftFromOffered(recipes, type, interaction.inventoryOffer());
        if (fromInv.isEmpty()) {
            return false;
        }
        interaction.acceptCraft(fromInv.get());
        return true;
    }
}
