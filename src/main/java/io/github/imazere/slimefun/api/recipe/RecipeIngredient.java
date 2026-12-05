package io.github.imazere.slimefun.api.recipe;

import java.util.Objects;
import java.util.Optional;

import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * One recipe input that can match a Slimefun id, a vanilla item id, or either.
 */
public final class RecipeIngredient {
    private final LogicalItemStack required;

    private RecipeIngredient(LogicalItemStack required) {
        this.required = Objects.requireNonNull(required, "required");
        if (required.isEmpty()) {
            throw new IllegalArgumentException("ingredient must not be empty");
        }
    }

    public static RecipeIngredient of(LogicalItemStack stack) {
        return new RecipeIngredient(Objects.requireNonNull(stack, "stack"));
    }

    public static RecipeIngredient ofSlimefun(SlimefunItemId id) {
        return ofSlimefun(id, 1);
    }

    public static RecipeIngredient ofSlimefun(SlimefunItemId id, int count) {
        return new RecipeIngredient(LogicalItemStack.ofSlimefun(id, count));
    }

    public static RecipeIngredient ofVanilla(String itemId) {
        return ofVanilla(itemId, 1);
    }

    public static RecipeIngredient ofVanilla(String itemId, int count) {
        return new RecipeIngredient(LogicalItemStack.ofVanilla(itemId, count));
    }

    public static RecipeIngredient either(SlimefunItemId slimefunId, String vanillaItemId) {
        return either(slimefunId, vanillaItemId, 1);
    }

    public static RecipeIngredient either(SlimefunItemId slimefunId, String vanillaItemId, int count) {
        return new RecipeIngredient(LogicalItemStack.of(slimefunId, vanillaItemId, count));
    }

    public LogicalItemStack required() {
        return required;
    }

    public int count() {
        return required.count();
    }

    public Optional<SlimefunItemId> slimefunId() {
        return required.slimefunId();
    }

    public Optional<String> vanillaItemId() {
        return required.vanillaItemId();
    }

    /**
     * True when {@code offered} is the same logical item and has at least {@link #count()} items.
     */
    public boolean matches(LogicalItemStack offered) {
        Objects.requireNonNull(offered, "offered");
        if (offered.isEmpty()) {
            return false;
        }
        if (offered.count() < required.count()) {
            return false;
        }
        return matchesIdentity(offered);
    }

    private boolean matchesIdentity(LogicalItemStack offered) {
        // Prefer Slimefun id when both sides have one.
        if (required.slimefunId().isPresent() && offered.slimefunId().isPresent()) {
            return required.slimefunId().get().equals(offered.slimefunId().get());
        }
        // Ingredient that accepts either SF or vanilla: match SF id OR vanilla id.
        if (required.slimefunId().isPresent() && required.vanillaItemId().isPresent()) {
            if (offered.slimefunId().filter(required.slimefunId().get()::equals).isPresent()) {
                return true;
            }
            return offered.vanillaItemId().filter(required.vanillaItemId().get()::equals).isPresent()
                    || (offered.slimefunId().isEmpty()
                            && offered.vanillaItemId()
                                    .filter(required.vanillaItemId().get()::equals)
                                    .isPresent());
        }
        if (required.slimefunId().isPresent()) {
            return offered.slimefunId().filter(required.slimefunId().get()::equals).isPresent();
        }
        // Vanilla-only ingredient: match vanilla id, or a bound SF stack that carries the same vanilla id.
        String vanilla = required.vanillaItemId().orElseThrow();
        if (offered.vanillaItemId().filter(vanilla::equals).isPresent()) {
            return true;
        }
        return false;
    }

    @Override
    public String toString() {
        return "RecipeIngredient[" + required + "]";
    }
}
