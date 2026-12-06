package io.github.imazere.slimefun.api.altar;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.recipe.RecipeRegistry;
import io.github.imazere.slimefun.api.recipe.RecipeType;
import io.github.imazere.slimefun.api.recipe.SlimefunRecipe;

/**
 * Ancient Altar ritual matching: catalyst (center) + pedestal offerings matched shapelessly as
 * {@link RecipeType#ANCIENT_ALTAR} ingredients (catalyst first, then pedestals).
 *
 * <p>Does not mutate inventories; callers consume stacks and spawn the result after a successful
 * match. Pedestal count is typically 1–8.
 */
public final class AncientAltarRitual {
    private AncientAltarRitual() {}

    public static Optional<SlimefunRecipe> findRecipe(
            RecipeRegistry recipes, LogicalItemStack catalyst, List<LogicalItemStack> pedestals) {
        Objects.requireNonNull(recipes, "recipes");
        Objects.requireNonNull(catalyst, "catalyst");
        Objects.requireNonNull(pedestals, "pedestals");
        if (catalyst.isEmpty()) {
            return Optional.empty();
        }
        List<LogicalItemStack> offered = new ArrayList<>(1 + pedestals.size());
        offered.add(catalyst);
        for (LogicalItemStack pedestal : pedestals) {
            Objects.requireNonNull(pedestal, "pedestal");
            if (!pedestal.isEmpty()) {
                offered.add(pedestal);
            }
        }
        return recipes.findShapeless(RecipeType.ANCIENT_ALTAR, offered);
    }

    /**
     * Convenience when the catalyst is the first element of {@code offerings} and the rest are
     * pedestals.
     */
    public static Optional<SlimefunRecipe> findRecipe(
            RecipeRegistry recipes, List<LogicalItemStack> offerings) {
        Objects.requireNonNull(offerings, "offerings");
        if (offerings.isEmpty()) {
            return Optional.empty();
        }
        LogicalItemStack catalyst = offerings.getFirst();
        List<LogicalItemStack> pedestals =
                offerings.size() == 1 ? List.of() : offerings.subList(1, offerings.size());
        return findRecipe(recipes, catalyst, pedestals);
    }
}
