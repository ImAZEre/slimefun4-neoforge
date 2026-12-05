package io.github.imazere.slimefun.api.food;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Registers {@link FoodComponent} definitions for Slimefun edible items.
 */
public final class FoodRegistry {
    private final Map<SlimefunItemId, FoodComponent> foods = new LinkedHashMap<>();

    public synchronized FoodComponent register(FoodComponent component) {
        Objects.requireNonNull(component, "component");
        if (foods.containsKey(component.itemId())) {
            throw new IllegalStateException("Food already registered: " + component.itemId());
        }
        foods.put(component.itemId(), component);
        return component;
    }

    public synchronized Optional<FoodComponent> get(SlimefunItemId itemId) {
        return Optional.ofNullable(foods.get(Objects.requireNonNull(itemId, "itemId")));
    }

    public synchronized Collection<FoodComponent> all() {
        return Collections.unmodifiableCollection(foods.values());
    }

    public synchronized int size() {
        return foods.size();
    }
}
