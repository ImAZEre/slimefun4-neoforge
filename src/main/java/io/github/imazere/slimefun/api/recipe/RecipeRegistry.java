package io.github.imazere.slimefun.api.recipe;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Registers recipe types and recipe stubs for later crafting / machine wiring.
 *
 * <p>Recipes are stored and queryable. Shapeless matching against {@link LogicalItemStack}
 * inputs is available via {@link #findShapeless}; full crafting simulation / JEI is deferred.
 */
public final class RecipeRegistry {
    private final Map<String, RecipeType> types = new LinkedHashMap<>();
    private final List<SlimefunRecipe> recipes = new ArrayList<>();
    private boolean frozen;

    public RecipeRegistry() {
        registerType(RecipeType.ENHANCED_CRAFTING_TABLE);
        registerType(RecipeType.SMELTERY);
        registerType(RecipeType.GRIND_STONE);
        registerType(RecipeType.ORE_CRUSHER);
        registerType(RecipeType.MACHINE);
        registerType(RecipeType.ANCIENT_ALTAR);
        registerType(RecipeType.MAGIC_WORKBENCH);
        registerType(RecipeType.ARMOR_FORGE);
        registerType(RecipeType.PICKAXE_OF_CONTAINMENT);
        registerType(RecipeType.NULL);
    }

    public synchronized RecipeType registerType(RecipeType type) {
        Objects.requireNonNull(type, "type");
        ensureMutable();
        String key = type.id();
        if (types.containsKey(key)) {
            throw new IllegalStateException("Recipe type already registered: " + key);
        }
        types.put(key, type);
        return type;
    }

    public synchronized Optional<RecipeType> getType(String id) {
        Objects.requireNonNull(id, "id");
        return Optional.ofNullable(types.get(id));
    }

    public synchronized Collection<RecipeType> types() {
        return Collections.unmodifiableCollection(types.values());
    }

    public synchronized SlimefunRecipe register(SlimefunRecipe recipe) {
        Objects.requireNonNull(recipe, "recipe");
        ensureMutable();
        if (!types.containsKey(recipe.type().id())) {
            throw new IllegalStateException("Unknown recipe type: " + recipe.type().id());
        }
        recipes.add(recipe);
        return recipe;
    }

    public synchronized List<SlimefunRecipe> recipes() {
        return Collections.unmodifiableList(recipes);
    }

    public synchronized List<SlimefunRecipe> byType(RecipeType type) {
        Objects.requireNonNull(type, "type");
        return recipes.stream().filter(r -> r.type().equals(type)).toList();
    }

    /** All recipes that produce {@code resultId} (guide recipe pages). */
    public synchronized List<SlimefunRecipe> byResult(SlimefunItemId resultId) {
        Objects.requireNonNull(resultId, "resultId");
        return recipes.stream().filter(r -> r.result().equals(resultId)).toList();
    }

    /** First recipe for {@code resultId}, if any. */
    public synchronized Optional<SlimefunRecipe> findByResult(SlimefunItemId resultId) {
        List<SlimefunRecipe> matches = byResult(resultId);
        return matches.isEmpty() ? Optional.empty() : Optional.of(matches.get(0));
    }

    public synchronized int size() {
        return recipes.size();
    }

    /**
     * Finds the first recipe of {@code type} whose ingredients match {@code offered} shapelessly.
     */
    public synchronized Optional<SlimefunRecipe> findShapeless(
            RecipeType type, List<LogicalItemStack> offered) {
        return RecipeMatcher.findShapeless(recipes, type, offered);
    }

    /**
     * For a full 3×3 {@code offered} grid, shaped recipes win over shapeless multiset collisions
     * (e.g. RGB-ordered Ancient Altar wool slots). Otherwise falls back to shapeless matching.
     */
    public synchronized Optional<SlimefunRecipe> findCrafting(
            RecipeType type, List<LogicalItemStack> offered) {
        if (offered.size() == 9) {
            List<SlimefunRecipe> matches = findAllCrafting(type, offered);
            if (matches.size() == 1) {
                return Optional.of(matches.get(0));
            }
            if (matches.size() > 1) {
                return Optional.empty();
            }
        }
        return findShapeless(type, offered);
    }

    /** Shaped match with per-station rotation when several recipes share the same grid. */
    public synchronized Optional<SlimefunRecipe> findCraftingAtStation(
            RecipeType type, List<LogicalItemStack> offered, long stationKey) {
        if (offered.size() == 9) {
            Optional<SlimefunRecipe> rotated =
                    CollidingShapedCraftPicker.pick(stationKey, findAllCrafting(type, offered));
            if (rotated.isPresent()) {
                return rotated;
            }
        }
        return findShapeless(type, offered);
    }

    /** Prefer a shaped match that produces {@code resultId} when several share the same grid. */
    public synchronized Optional<SlimefunRecipe> findCrafting(
            RecipeType type, List<LogicalItemStack> offered, SlimefunItemId resultId) {
        Objects.requireNonNull(resultId, "resultId");
        if (offered.size() == 9) {
            Optional<SlimefunRecipe> preferred =
                    RecipeMatcher.findCraftingForResult(recipes, type, offered, resultId);
            if (preferred.isPresent()) {
                return preferred;
            }
        }
        return findCrafting(type, offered);
    }

    public synchronized List<SlimefunRecipe> findAllCrafting(
            RecipeType type, List<LogicalItemStack> offered) {
        if (offered.size() != 9) {
            return List.of();
        }
        return RecipeMatcher.findAllCrafting(recipes, type, offered);
    }

    public synchronized void freeze() {
        frozen = true;
    }

    public synchronized boolean isFrozen() {
        return frozen;
    }

    private void ensureMutable() {
        if (frozen) {
            throw new IllegalStateException("RecipeRegistry is frozen; cannot register more recipes");
        }
    }
}
