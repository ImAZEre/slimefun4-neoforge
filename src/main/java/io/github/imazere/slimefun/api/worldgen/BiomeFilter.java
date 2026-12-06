package io.github.imazere.slimefun.api.worldgen;

import java.util.Collection;
import java.util.Objects;
import java.util.Set;

/**
 * Shared biome / biome-tag matching for ore, plant, and structure feature definitions.
 *
 * <p>Entries may be exact biome ids ({@code minecraft:plains}) or biome tags prefixed with
 * {@code #} ({@code #minecraft:is_forest}). Tag membership is supplied by the worldgen bridge via
 * {@code taggedBiomeIds}.
 */
public final class BiomeFilter {
    private BiomeFilter() {}

    /**
     * @param allowed empty = unrestricted
     * @param biomeId current biome registry id
     * @param taggedBiomeIds biome tags that currently contain {@code biomeId} (each as
     *     {@code #namespace:path})
     */
    public static boolean matches(
            Collection<String> allowed, String biomeId, Set<String> taggedBiomeIds) {
        Objects.requireNonNull(allowed, "allowed");
        Objects.requireNonNull(biomeId, "biomeId");
        Objects.requireNonNull(taggedBiomeIds, "taggedBiomeIds");
        if (allowed.isEmpty()) {
            return true;
        }
        for (String entry : allowed) {
            if (entry.startsWith("#")) {
                if (taggedBiomeIds.contains(entry)) {
                    return true;
                }
            } else if (entry.equals(biomeId)) {
                return true;
            }
        }
        return false;
    }

    /** Convenience when no tag resolution is available (exact ids only; tags never match). */
    public static boolean matchesExactOrEmpty(Collection<String> allowed, String biomeId) {
        return matches(allowed, biomeId, Set.of());
    }
}
