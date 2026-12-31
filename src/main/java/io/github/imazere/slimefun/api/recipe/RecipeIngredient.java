package io.github.imazere.slimefun.api.recipe;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * One recipe input that can match a Slimefun id, a vanilla item id, either, or a tag/choice set
 * (upstream MaterialChoice cycling).
 */
public final class RecipeIngredient {
    /** Matches an empty crafting grid slot in shaped 3×3 recipes. */
    public static final RecipeIngredient EMPTY_SLOT = new RecipeIngredient(LogicalItemStack.EMPTY, List.of(), true);

    private final LogicalItemStack required;
    private final List<String> alternatives;
    private final boolean emptySlot;
    private final boolean weaknessPotion;

    private RecipeIngredient(LogicalItemStack required, List<String> alternatives) {
        this(required, alternatives, false, false);
    }

    private RecipeIngredient(LogicalItemStack required, List<String> alternatives, boolean emptySlot) {
        this(required, alternatives, emptySlot, false);
    }

    private RecipeIngredient(
            LogicalItemStack required, List<String> alternatives, boolean emptySlot, boolean weaknessPotion) {
        this.required = Objects.requireNonNull(required, "required");
        if (!emptySlot && required.isEmpty()) {
            throw new IllegalArgumentException("ingredient must not be empty");
        }
        this.alternatives = List.copyOf(Objects.requireNonNull(alternatives, "alternatives"));
        this.emptySlot = emptySlot;
        this.weaknessPotion = weaknessPotion;
    }

    /** Center slot of the magical zombie pills magic-workbench recipe (upstream weakness potion). */
    public static RecipeIngredient ofWeaknessPotion() {
        return new RecipeIngredient(
                LogicalItemStack.ofVanilla("minecraft:potion", 1).withWeaknessPotion(), List.of(), false, true);
    }

    public boolean isEmptySlot() {
        return emptySlot;
    }

    public static RecipeIngredient of(LogicalItemStack stack) {
        return new RecipeIngredient(Objects.requireNonNull(stack, "stack"), List.of());
    }

    public static RecipeIngredient ofSlimefun(SlimefunItemId id) {
        return ofSlimefun(id, 1);
    }

    public static RecipeIngredient ofSlimefun(SlimefunItemId id, int count) {
        return new RecipeIngredient(LogicalItemStack.ofSlimefun(id, count), List.of());
    }

    public static RecipeIngredient ofVanilla(String itemId) {
        return ofVanilla(itemId, 1);
    }

    public static RecipeIngredient ofVanilla(String itemId, int count) {
        return new RecipeIngredient(LogicalItemStack.ofVanilla(itemId, count), List.of());
    }

    public static RecipeIngredient either(SlimefunItemId slimefunId, String vanillaItemId) {
        return either(slimefunId, vanillaItemId, 1);
    }

    public static RecipeIngredient either(SlimefunItemId slimefunId, String vanillaItemId, int count) {
        return new RecipeIngredient(LogicalItemStack.of(slimefunId, vanillaItemId, count), List.of());
    }

    /** Tag / MaterialChoice-style ingredient with multiple vanilla ids to cycle in the guide. */
    public static RecipeIngredient ofChoices(List<String> vanillaItemIds, int count) {
        Objects.requireNonNull(vanillaItemIds, "vanillaItemIds");
        if (vanillaItemIds.isEmpty()) {
            throw new IllegalArgumentException("vanillaItemIds must not be empty");
        }
        String first = Objects.requireNonNull(vanillaItemIds.getFirst(), "vanillaItemIds[0]");
        return new RecipeIngredient(LogicalItemStack.ofVanilla(first, count), vanillaItemIds);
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

    /** Vanilla item ids for MaterialChoice / tag cycling (may be empty). */
    public List<String> alternatives() {
        return alternatives;
    }

    public boolean hasAlternatives() {
        return alternatives.size() > 1;
    }

    /** Picks the alternative at {@code cycleTick} for guide display. */
    public LogicalItemStack displayForCycle(int cycleTick) {
        if (alternatives.isEmpty()) {
            return required;
        }
        int index = Math.floorMod(cycleTick, alternatives.size());
        return LogicalItemStack.ofVanilla(alternatives.get(index), required.count());
    }

    /**
     * True when {@code offered} is the same logical item and has at least {@link #count()} items.
     */
    public boolean matches(LogicalItemStack offered) {
        Objects.requireNonNull(offered, "offered");
        if (emptySlot) {
            return offered.isEmpty();
        }
        if (offered.isEmpty()) {
            return false;
        }
        if (offered.count() < required.count()) {
            return false;
        }
        if (weaknessPotion) {
            if (offered.equals(required)) {
                return true;
            }
            if (!offered.weaknessPotion()) {
                return false;
            }
        }
        if (!alternatives.isEmpty()) {
            Optional<String> offeredVanilla = offered.vanillaItemId();
            if (offeredVanilla.isPresent() && alternatives.contains(offeredVanilla.get())) {
                return true;
            }
        }
        return matchesIdentity(offered);
    }

    private boolean matchesIdentity(LogicalItemStack offered) {
        if (required.slimefunId().isPresent() && offered.slimefunId().isPresent()) {
            return required.slimefunId().get().equals(offered.slimefunId().get());
        }
        if (required.slimefunId().isPresent() && required.vanillaItemId().isPresent()) {
            if (offered.slimefunId().filter(required.slimefunId().get()::equals).isPresent()) {
                return true;
            }
            return offered.vanillaItemId().filter(required.vanillaItemId().get()::equals).isPresent();
        }
        if (required.slimefunId().isPresent()) {
            return offered.slimefunId().filter(required.slimefunId().get()::equals).isPresent();
        }
        String vanilla = required.vanillaItemId().orElseThrow();
        return offered.vanillaItemId().filter(vanilla::equals).isPresent();
    }

    @Override
    public String toString() {
        return "RecipeIngredient[" + required + (alternatives.isEmpty() ? "" : " alts=" + alternatives) + "]";
    }
}
