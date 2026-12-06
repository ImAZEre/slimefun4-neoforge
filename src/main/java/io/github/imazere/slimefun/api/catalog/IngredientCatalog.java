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
     * Seeds a minimal core ingredient set (dusts / ingots / alloy / motor / capacitor) used as
     * hooks for addon recipes. Ids mirror classic Slimefun naming under the {@code slimefun}
     * namespace.
     */
    public static IngredientCatalog createDefaultSeed() {
        IngredientCatalog catalog = new IngredientCatalog();
        seed(catalog, "aluminum_dust", IngredientCategory.DUST, "Aluminum Dust");
        seed(catalog, "copper_dust", IngredientCategory.DUST, "Copper Dust");
        seed(catalog, "gold_dust", IngredientCategory.DUST, "Gold Dust");
        seed(catalog, "iron_dust", IngredientCategory.DUST, "Iron Dust");
        seed(catalog, "lead_dust", IngredientCategory.DUST, "Lead Dust");
        seed(catalog, "silver_dust", IngredientCategory.DUST, "Silver Dust");
        seed(catalog, "tin_dust", IngredientCategory.DUST, "Tin Dust");
        seed(catalog, "zinc_dust", IngredientCategory.DUST, "Zinc Dust");
        seed(catalog, "magnesium_dust", IngredientCategory.DUST, "Magnesium Dust");

        seed(catalog, "aluminum_ingot", IngredientCategory.INGOT, "Aluminum Ingot");
        seed(catalog, "copper_ingot", IngredientCategory.INGOT, "Copper Ingot");
        seed(catalog, "lead_ingot", IngredientCategory.INGOT, "Lead Ingot");
        seed(catalog, "silver_ingot", IngredientCategory.INGOT, "Silver Ingot");
        seed(catalog, "tin_ingot", IngredientCategory.INGOT, "Tin Ingot");
        seed(catalog, "zinc_ingot", IngredientCategory.INGOT, "Zinc Ingot");
        seed(catalog, "magnesium_ingot", IngredientCategory.INGOT, "Magnesium Ingot");

        seed(catalog, "bronze_ingot", IngredientCategory.ALLOY, "Bronze Ingot");
        seed(catalog, "billon_ingot", IngredientCategory.ALLOY, "Billon Ingot");
        seed(catalog, "brass_ingot", IngredientCategory.ALLOY, "Brass Ingot");
        seed(catalog, "steel_ingot", IngredientCategory.ALLOY, "Steel Ingot");
        seed(catalog, "damascus_steel_ingot", IngredientCategory.ALLOY, "Damascus Steel Ingot");
        seed(catalog, "reinforced_alloy_ingot", IngredientCategory.ALLOY, "Reinforced Alloy Ingot");

        seed(catalog, "copper_plate", IngredientCategory.PLATE, "Copper Plate");
        seed(catalog, "iron_plate", IngredientCategory.PLATE, "Iron Plate");
        seed(catalog, "gold_plate", IngredientCategory.PLATE, "Gold Plate");
        seed(catalog, "steel_plate", IngredientCategory.PLATE, "Steel Plate");

        seed(catalog, "electric_motor", IngredientCategory.MOTOR, "Electric Motor");
        seed(catalog, "electromagnet", IngredientCategory.MOTOR, "Electromagnet");
        seed(catalog, "heating_coil", IngredientCategory.TOOL_PART, "Heating Coil");
        seed(catalog, "small_capacitor", IngredientCategory.CAPACITOR, "Small Capacitor");
        seed(catalog, "medium_capacitor", IngredientCategory.CAPACITOR, "Medium Capacitor");
        seed(catalog, "large_capacitor", IngredientCategory.CAPACITOR, "Large Capacitor");
        return catalog;
    }

    private static void seed(
            IngredientCatalog catalog, String path, IngredientCategory category, String name) {
        catalog.register(SlimefunItemId.parse("slimefun:" + path), category, name);
    }

    private void ensureMutable() {
        if (frozen) {
            throw new IllegalStateException("IngredientCatalog is frozen");
        }
    }
}
