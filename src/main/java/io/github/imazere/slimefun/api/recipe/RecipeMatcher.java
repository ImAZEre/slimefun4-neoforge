package io.github.imazere.slimefun.api.recipe;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Matches offered stacks against recipe ingredients (shaped or shapeless).
 */
public final class RecipeMatcher {
    private RecipeMatcher() {}

    /**
     * Shapeless: every non-empty ingredient must be satisfied by a distinct offered stack;
     * extra empty offered slots are ignored; extra non-empty offered stacks fail the match.
     */
    public static boolean matchesShapeless(SlimefunRecipe recipe, List<LogicalItemStack> offered) {
        Objects.requireNonNull(recipe, "recipe");
        Objects.requireNonNull(offered, "offered");
        if (recipe.ingredients().stream().anyMatch(RecipeIngredient::isEmptySlot)) {
            return false;
        }
        List<LogicalItemStack> remaining = new ArrayList<>();
        for (LogicalItemStack stack : offered) {
            if (stack != null && !stack.isEmpty()) {
                remaining.add(stack);
            }
        }
        if (remaining.size() != recipe.ingredients().size()) {
            return false;
        }
        boolean[] used = new boolean[remaining.size()];
        for (RecipeIngredient ingredient : recipe.ingredients()) {
            boolean found = false;
            for (int i = 0; i < remaining.size(); i++) {
                if (used[i]) {
                    continue;
                }
                if (ingredient.matches(remaining.get(i))) {
                    used[i] = true;
                    found = true;
                    break;
                }
            }
            if (!found) {
                return false;
            }
        }
        return true;
    }

    /**
     * Shaped: positional match; empty ingredient slots require empty offered slots.
     * Lists are padded/truncated to the recipe size for comparison of the first N slots.
     */
    public static boolean matchesShaped(SlimefunRecipe recipe, List<LogicalItemStack> offered) {
        Objects.requireNonNull(recipe, "recipe");
        Objects.requireNonNull(offered, "offered");
        List<RecipeIngredient> ingredients = recipe.ingredients();
        if (offered.size() < ingredients.size()) {
            return false;
        }
        for (int i = 0; i < ingredients.size(); i++) {
            RecipeIngredient ingredient = ingredients.get(i);
            LogicalItemStack stack = offered.get(i) == null ? LogicalItemStack.EMPTY : offered.get(i);
            if (ingredient == null) {
                if (!stack.isEmpty()) {
                    return false;
                }
                continue;
            }
            if (!ingredient.matches(stack)) {
                return false;
            }
        }
        // Trailing offered slots must be empty.
        for (int i = ingredients.size(); i < offered.size(); i++) {
            LogicalItemStack stack = offered.get(i);
            if (stack != null && !stack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    public static Optional<SlimefunRecipe> findShapeless(
            Iterable<SlimefunRecipe> recipes, RecipeType type, List<LogicalItemStack> offered) {
        Objects.requireNonNull(recipes, "recipes");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(offered, "offered");
        for (SlimefunRecipe recipe : recipes) {
            if (recipe.type().equals(type) && matchesShapeless(recipe, offered)) {
                return Optional.of(recipe);
            }
        }
        return Optional.empty();
    }

    /** First shaped recipe of {@code type} whose 9 slots match {@code grid} (registration order). */
    public static Optional<SlimefunRecipe> findCrafting(
            Iterable<SlimefunRecipe> recipes, RecipeType type, List<LogicalItemStack> grid) {
        Objects.requireNonNull(recipes, "recipes");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(grid, "grid");
        for (SlimefunRecipe recipe : recipes) {
            if (!recipe.type().equals(type) || recipe.ingredients().size() != 9) {
                continue;
            }
            if (matchesShaped(recipe, grid)) {
                return Optional.of(recipe);
            }
        }
        return Optional.empty();
    }

    public static List<SlimefunRecipe> findAllCrafting(
            Iterable<SlimefunRecipe> recipes, RecipeType type, List<LogicalItemStack> grid) {
        Objects.requireNonNull(recipes, "recipes");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(grid, "grid");
        List<SlimefunRecipe> matches = new ArrayList<>();
        if (grid.size() != 9) {
            return matches;
        }
        for (SlimefunRecipe recipe : recipes) {
            if (!recipe.type().equals(type) || recipe.ingredients().size() != 9) {
                continue;
            }
            if (matchesShaped(recipe, grid)) {
                matches.add(recipe);
            }
        }
        return matches;
    }

    public static Optional<SlimefunRecipe> findCraftingForResult(
            Iterable<SlimefunRecipe> recipes,
            RecipeType type,
            List<LogicalItemStack> grid,
            SlimefunItemId result) {
        Objects.requireNonNull(result, "result");
        return findAllCrafting(recipes, type, grid).stream()
                .filter(r -> r.result().equals(result))
                .findFirst();
    }
}
