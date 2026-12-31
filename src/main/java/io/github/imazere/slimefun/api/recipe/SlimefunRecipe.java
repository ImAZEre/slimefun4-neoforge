package io.github.imazere.slimefun.api.recipe;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Immutable recipe: typed ingredients and a single result id.
 *
 * <p>Ingredients may be Slimefun ids and/or vanilla item ids via {@link RecipeIngredient}.
 * Legacy constructors accepting {@link SlimefunItemId} inputs remain supported.
 */
public final class SlimefunRecipe {
    private final SlimefunItemId result;
    private final RecipeType type;
    private final List<RecipeIngredient> ingredients;

    /**
     * Legacy constructor: each input id becomes a Slimefun-only ingredient of count 1.
     */
    public SlimefunRecipe(SlimefunItemId result, RecipeType type, List<SlimefunItemId> inputs) {
        this.result = Objects.requireNonNull(result, "result");
        this.type = Objects.requireNonNull(type, "type");
        this.ingredients = List.copyOf(toIngredients(inputs));
    }

    private SlimefunRecipe(
            SlimefunItemId result, RecipeType type, List<RecipeIngredient> ingredients, boolean marker) {
        this.result = Objects.requireNonNull(result, "result");
        this.type = Objects.requireNonNull(type, "type");
        this.ingredients = List.copyOf(Objects.requireNonNull(ingredients, "ingredients"));
    }

    public static SlimefunRecipe ofIngredients(
            SlimefunItemId result, RecipeType type, List<RecipeIngredient> ingredients) {
        return new SlimefunRecipe(result, type, ingredients, true);
    }

    public static SlimefunRecipe ofIngredients(
            SlimefunItemId result, RecipeType type, RecipeIngredient... ingredients) {
        Objects.requireNonNull(ingredients, "ingredients");
        return ofIngredients(result, type, List.of(ingredients));
    }

    /** Mob / interact / barter items with no configured grid in upstream ItemSetup. */
    public static SlimefunRecipe ofIngredients(SlimefunItemId result, RecipeType type) {
        return ofIngredients(result, type, List.<RecipeIngredient>of());
    }

    public SlimefunItemId result() {
        return result;
    }

    public RecipeType type() {
        return type;
    }

    /**
     * Legacy view: Slimefun ids present on ingredients (vanilla-only ingredients omitted).
     */
    public List<SlimefunItemId> inputs() {
        List<SlimefunItemId> ids = new ArrayList<>();
        for (RecipeIngredient ingredient : ingredients) {
            ingredient.slimefunId().ifPresent(ids::add);
        }
        return List.copyOf(ids);
    }

    public List<RecipeIngredient> ingredients() {
        return ingredients;
    }

    private static List<RecipeIngredient> toIngredients(List<SlimefunItemId> inputs) {
        Objects.requireNonNull(inputs, "inputs");
        List<RecipeIngredient> list = new ArrayList<>(inputs.size());
        for (SlimefunItemId id : inputs) {
            list.add(RecipeIngredient.ofSlimefun(Objects.requireNonNull(id, "input")));
        }
        return list;
    }
}
