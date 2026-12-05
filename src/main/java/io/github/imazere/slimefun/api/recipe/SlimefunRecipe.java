package io.github.imazere.slimefun.api.recipe;

import java.util.List;
import java.util.Objects;

import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Immutable recipe stub: typed inputs and a single result id.
 *
 * <p>Ingredient matching against Minecraft item stacks is deferred; for now inputs are logical
 * {@link SlimefunItemId}s so addons can register recipes early.
 */
public final class SlimefunRecipe {
    private final SlimefunItemId result;
    private final RecipeType type;
    private final List<SlimefunItemId> inputs;

    public SlimefunRecipe(SlimefunItemId result, RecipeType type, List<SlimefunItemId> inputs) {
        this.result = Objects.requireNonNull(result, "result");
        this.type = Objects.requireNonNull(type, "type");
        this.inputs = List.copyOf(Objects.requireNonNull(inputs, "inputs"));
    }

    public SlimefunItemId result() {
        return result;
    }

    public RecipeType type() {
        return type;
    }

    public List<SlimefunItemId> inputs() {
        return inputs;
    }
}
