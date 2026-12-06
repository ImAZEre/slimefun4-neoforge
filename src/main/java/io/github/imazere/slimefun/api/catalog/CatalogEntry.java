package io.github.imazere.slimefun.api.catalog;

import java.util.Objects;

import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * One catalogued core ingredient / component.
 *
 * @param id Slimefun item id (may be registered later into {@code ItemRegistry})
 * @param category coarse bucket for guide / JEI grouping hooks
 * @param displayName human label
 */
public record CatalogEntry(SlimefunItemId id, IngredientCategory category, String displayName) {
    public CatalogEntry {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(category, "category");
        Objects.requireNonNull(displayName, "displayName");
        if (displayName.isBlank()) {
            throw new IllegalArgumentException("displayName must not be blank");
        }
    }

    public static CatalogEntry of(SlimefunItemId id, IngredientCategory category, String displayName) {
        return new CatalogEntry(id, category, displayName);
    }
}
