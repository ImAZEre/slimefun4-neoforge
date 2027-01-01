package io.github.imazere.slimefun.api.recipe;

import java.util.Locale;
import java.util.Objects;

/**
 * Categorises how a recipe is crafted or processed (enhanced crafting table, smeltery, machine, …).
 *
 * <p>Built-in types are stubs for the first API cut; addons may register additional types via
 * {@link RecipeRegistry#registerType(RecipeType)}.
 */
public final class RecipeType {
    public static final RecipeType ENHANCED_CRAFTING_TABLE =
            new RecipeType("slimefun", "enhanced_crafting_table");
    public static final RecipeType SMELTERY = new RecipeType("slimefun", "smeltery");
    public static final RecipeType GRIND_STONE = new RecipeType("slimefun", "grind_stone");
    public static final RecipeType ORE_CRUSHER = new RecipeType("slimefun", "ore_crusher");
    public static final RecipeType MACHINE = new RecipeType("slimefun", "machine");
    /** Pedestal-ring ritual crafting (Ancient Altar). */
    public static final RecipeType ANCIENT_ALTAR = new RecipeType("slimefun", "ancient_altar");
    public static final RecipeType MAGIC_WORKBENCH = new RecipeType("slimefun", "magic_workbench");
    public static final RecipeType ARMOR_FORGE = new RecipeType("slimefun", "armor_forge");
    /** Display-only recipe on {@code pickaxe_of_containment} (broken spawner obtainability). */
    public static final RecipeType PICKAXE_OF_CONTAINMENT =
            new RecipeType("slimefun", "pickaxe_of_containment");
    public static final RecipeType NULL = new RecipeType("slimefun", "null");

    private final String namespace;
    private final String path;

    public RecipeType(String namespace, String path) {
        this.namespace = requireToken(namespace, "namespace");
        this.path = requireToken(path, "path");
    }

    public String namespace() {
        return namespace;
    }

    public String path() {
        return path;
    }

    public String id() {
        return namespace + ':' + path;
    }

    @Override
    public String toString() {
        return id();
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof RecipeType other)) {
            return false;
        }
        return namespace.equals(other.namespace) && path.equals(other.path);
    }

    @Override
    public int hashCode() {
        return Objects.hash(namespace, path);
    }

    private static String requireToken(String value, String label) {
        Objects.requireNonNull(value, label);
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException(label + " must not be empty");
        }
        return normalized;
    }
}
