package io.github.imazere.slimefun.api.worldgen;

import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Surface plant / bush placement request for ExoticGarden-style worldgen.
 */
public final class PlantFeatureDefinition {
    private final SlimefunItemId id;
    private final SlimefunItemId plantBlockId;
    private final String soilBlockId;
    private final int triesPerChunk;
    private final Set<String> biomes;
    private final Set<String> dimensions;

    private PlantFeatureDefinition(
            SlimefunItemId id,
            SlimefunItemId plantBlockId,
            String soilBlockId,
            int triesPerChunk,
            Set<String> biomes,
            Set<String> dimensions) {
        this.id = Objects.requireNonNull(id, "id");
        this.plantBlockId = Objects.requireNonNull(plantBlockId, "plantBlockId");
        Objects.requireNonNull(soilBlockId, "soilBlockId");
        if (soilBlockId.isBlank()) {
            throw new IllegalArgumentException("soilBlockId must not be blank");
        }
        this.soilBlockId = soilBlockId;
        if (triesPerChunk < 0) {
            throw new IllegalArgumentException("triesPerChunk must be >= 0");
        }
        this.triesPerChunk = triesPerChunk;
        this.biomes = Set.copyOf(biomes);
        this.dimensions = Set.copyOf(dimensions);
    }

    public static Builder builder(SlimefunItemId id) {
        return new Builder(id);
    }

    public SlimefunItemId id() {
        return id;
    }

    public SlimefunItemId plantBlockId() {
        return plantBlockId;
    }

    public String soilBlockId() {
        return soilBlockId;
    }

    public int triesPerChunk() {
        return triesPerChunk;
    }

    public Set<String> biomes() {
        return biomes;
    }

    public Set<String> dimensions() {
        return dimensions;
    }

    public static final class Builder {
        private final SlimefunItemId id;
        private SlimefunItemId plantBlockId;
        private String soilBlockId = "minecraft:grass_block";
        private int triesPerChunk = 4;
        private final Set<String> biomes = new LinkedHashSet<>();
        private final Set<String> dimensions = new LinkedHashSet<>();

        private Builder(SlimefunItemId id) {
            this.id = Objects.requireNonNull(id, "id");
            this.plantBlockId = id;
        }

        public Builder plantBlock(SlimefunItemId plantBlockId) {
            this.plantBlockId = Objects.requireNonNull(plantBlockId, "plantBlockId");
            return this;
        }

        public Builder soilBlock(String soilBlockId) {
            Objects.requireNonNull(soilBlockId, "soilBlockId");
            if (soilBlockId.isBlank()) {
                throw new IllegalArgumentException("soilBlockId must not be blank");
            }
            this.soilBlockId = soilBlockId.trim();
            return this;
        }

        public Builder triesPerChunk(int triesPerChunk) {
            if (triesPerChunk < 0) {
                throw new IllegalArgumentException("triesPerChunk must be >= 0");
            }
            this.triesPerChunk = triesPerChunk;
            return this;
        }

        public Builder biome(String biomeId) {
            Objects.requireNonNull(biomeId, "biomeId");
            if (!biomeId.isBlank()) {
                biomes.add(biomeId.trim());
            }
            return this;
        }

        public Builder dimension(String dimensionId) {
            Objects.requireNonNull(dimensionId, "dimensionId");
            if (!dimensionId.isBlank()) {
                dimensions.add(dimensionId.trim());
            }
            return this;
        }

        public PlantFeatureDefinition build() {
            return new PlantFeatureDefinition(
                    id, plantBlockId, soilBlockId, triesPerChunk, biomes, dimensions);
        }
    }
}
