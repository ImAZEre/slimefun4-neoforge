package io.github.imazere.slimefun.api.geo;

import java.util.Objects;
import java.util.Optional;

import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Upstream {@code GEOResource} definition (chunk supplies for GEO Miner / Oil Pump).
 */
public final class GeoResource {
    public enum Dimension {
        OVERWORLD,
        NETHER,
        END
    }

    private final String key;
    private final String displayName;
    private final SlimefunItemId itemId;
    private final int maxDeviation;
    private final boolean obtainableFromGeoMiner;
    private final int defaultOverworldSupply;
    private final int defaultNetherSupply;
    private final int defaultEndSupply;
    private final BiomeMap biomeMap;

    public GeoResource(
            String key,
            String displayName,
            SlimefunItemId itemId,
            int maxDeviation,
            boolean obtainableFromGeoMiner,
            int defaultOverworldSupply,
            int defaultNetherSupply,
            int defaultEndSupply) {
        this(
                key,
                displayName,
                itemId,
                maxDeviation,
                obtainableFromGeoMiner,
                defaultOverworldSupply,
                defaultNetherSupply,
                defaultEndSupply,
                BiomeMap.empty());
    }

    public GeoResource(
            String key,
            String displayName,
            SlimefunItemId itemId,
            int maxDeviation,
            boolean obtainableFromGeoMiner,
            int defaultOverworldSupply,
            int defaultNetherSupply,
            int defaultEndSupply,
            BiomeMap biomeMap) {
        this.key = Objects.requireNonNull(key, "key").trim();
        if (this.key.isEmpty()) {
            throw new IllegalArgumentException("key must not be blank");
        }
        this.displayName = Objects.requireNonNull(displayName, "displayName");
        this.itemId = Objects.requireNonNull(itemId, "itemId");
        if (maxDeviation < 0) {
            throw new IllegalArgumentException("maxDeviation must be >= 0");
        }
        this.maxDeviation = maxDeviation;
        this.obtainableFromGeoMiner = obtainableFromGeoMiner;
        this.defaultOverworldSupply = Math.max(0, defaultOverworldSupply);
        this.defaultNetherSupply = Math.max(0, defaultNetherSupply);
        this.defaultEndSupply = Math.max(0, defaultEndSupply);
        this.biomeMap = Objects.requireNonNull(biomeMap, "biomeMap");
    }

    public String key() {
        return key;
    }

    public String displayName() {
        return displayName;
    }

    public SlimefunItemId itemId() {
        return itemId;
    }

    public int maxDeviation() {
        return maxDeviation;
    }

    public boolean obtainableFromGeoMiner() {
        return obtainableFromGeoMiner;
    }

    public BiomeMap biomeMap() {
        return biomeMap;
    }

    public int defaultSupply(Dimension dimension) {
        Objects.requireNonNull(dimension, "dimension");
        return switch (dimension) {
            case OVERWORLD -> defaultOverworldSupply;
            case NETHER -> defaultNetherSupply;
            case END -> defaultEndSupply;
        };
    }

    /**
     * Supply for a chunk scan using optional biome id (falls back to dimension default).
     */
    public int supplyFor(Dimension dimension, Optional<String> biomeId) {
        Objects.requireNonNull(dimension, "dimension");
        Objects.requireNonNull(biomeId, "biomeId");
        int fallback = defaultSupply(dimension);
        if (biomeId.isEmpty() || biomeMap.size() == 0) {
            return fallback;
        }
        return biomeMap.getOrDefault(biomeId.get(), fallback);
    }
}
