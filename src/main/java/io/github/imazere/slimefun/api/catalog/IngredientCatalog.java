package io.github.imazere.slimefun.api.catalog;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import io.github.imazere.slimefun.api.item.ItemRegistry;
import io.github.imazere.slimefun.api.item.SlimefunItem;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Hooks for the SF-core ingredient catalog: register logical entries, query by category, and
 * optionally materialize them into an {@link ItemRegistry}.
 *
 * <p>Does not bind Minecraft items by itself — addons / core content waves call
 * {@link #materialize(ItemRegistry)} then the item bridge.
 */
public final class IngredientCatalog {
    private final Map<SlimefunItemId, CatalogEntry> entries = new LinkedHashMap<>();
    private boolean frozen;

    public synchronized CatalogEntry register(CatalogEntry entry) {
        Objects.requireNonNull(entry, "entry");
        ensureMutable();
        if (entries.containsKey(entry.id())) {
            throw new IllegalStateException("Catalog entry already registered: " + entry.id());
        }
        entries.put(entry.id(), entry);
        return entry;
    }

    public synchronized CatalogEntry register(
            SlimefunItemId id, IngredientCategory category, String displayName) {
        return register(CatalogEntry.of(id, category, displayName));
    }

    public synchronized Optional<CatalogEntry> get(SlimefunItemId id) {
        return Optional.ofNullable(entries.get(Objects.requireNonNull(id, "id")));
    }

    public synchronized List<CatalogEntry> byCategory(IngredientCategory category) {
        Objects.requireNonNull(category, "category");
        return entries.values().stream().filter(e -> e.category() == category).toList();
    }

    public synchronized Collection<CatalogEntry> entries() {
        return Collections.unmodifiableCollection(entries.values());
    }

    public synchronized int size() {
        return entries.size();
    }

    /**
     * Registers each catalog entry as a {@link SlimefunItem} when missing from {@code items}.
     *
     * @return number of newly registered items
     */
    public synchronized int materialize(ItemRegistry items) {
        Objects.requireNonNull(items, "items");
        int created = 0;
        for (CatalogEntry entry : entries.values()) {
            if (items.get(entry.id()).isEmpty()) {
                items.register(new SlimefunItem(entry.id(), entry.displayName()));
                created++;
            }
        }
        return created;
    }

    public synchronized void freeze() {
        frozen = true;
    }

    public synchronized boolean isFrozen() {
        return frozen;
    }

    /**
     * Seeds the core Slimefun4 ingredient / item roster used as hooks for addon recipes and
     * inventory coverage. Ids mirror classic {@code SlimefunItemStack} naming under the
     * {@code slimefun} namespace (plus a few plate / electromagnet aliases for addon hooks).
     *
     * <p>Entries are catalog hooks only — materialize into {@link ItemRegistry} via
     * {@link #materialize(ItemRegistry)}; Minecraft binding and machine behaviour remain later
     * content waves.
     */
    public static IngredientCatalog createDefaultSeed() {
        IngredientCatalog catalog = new IngredientCatalog();
        CoreCatalogSeeds.apply(catalog);
        return catalog;
    }

    private void ensureMutable() {
        if (frozen) {
            throw new IllegalStateException("IngredientCatalog is frozen");
        }
    }
}
