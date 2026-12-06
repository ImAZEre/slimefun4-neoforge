package io.github.imazere.slimefun.api.worldgen;

import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Addon ore generation request (vein size / Y range / biomes) for NeoForge biome modifiers.
 */
public final class OreFeatureDefinition {
    private final SlimefunItemId id;
    private final SlimefunItemId oreBlockId;
    private final String replaceBlockId;
    private final int veinSize;
    private final int countPerChunk;
    private final int minY;
    private final int maxY;
    private final Set<String> biomes;
    private final Set<String> dimensions;

    private OreFeatureDefinition(
            SlimefunItemId id,
            SlimefunItemId oreBlockId,
            String replaceBlockId,
            int veinSize,
            int countPerChunk,
            int minY,
            int maxY,
            Set<String> biomes,
            Set<String> dimensions) {
        this.id = Objects.requireNonNull(id, "id");
        this.oreBlockId = Objects.requireNonNull(oreBlockId, "oreBlockId");
        Objects.requireNonNull(replaceBlockId, "replaceBlockId");
        if (replaceBlockId.isBlank()) {
            throw new IllegalArgumentException("replaceBlockId must not be blank");
        }
        this.replaceBlockId = replaceBlockId;
        if (veinSize < 1) {
            throw new IllegalArgumentException("veinSize must be >= 1");
        }
        if (countPerChunk < 0) {
            throw new IllegalArgumentException("countPerChunk must be >= 0");
        }
        if (minY > maxY) {
            throw new IllegalArgumentException("minY must be <= maxY");
        }
        this.veinSize = veinSize;
        this.countPerChunk = countPerChunk;
        this.minY = minY;
        this.maxY = maxY;
        this.biomes = Set.copyOf(biomes);
        this.dimensions = Set.copyOf(dimensions);
    }

    public static Builder builder(SlimefunItemId id) {
        return new Builder(id);
    }

    public SlimefunItemId id() {
        return id;
    }

    public SlimefunItemId oreBlockId() {
        return oreBlockId;
    }

    public String replaceBlockId() {
        return replaceBlockId;
    }

    public int veinSize() {
        return veinSize;
    }

    public int countPerChunk() {
        return countPerChunk;
    }

    public int minY() {
        return minY;
    }

    public int maxY() {
        return maxY;
    }

    /**
     * Empty = all biomes. Entries may be exact biome ids or {@code #tag} ids (see {@link
     * BiomeFilter}).
     */
    public Set<String> biomes() {
        return biomes;
    }

    /** Empty = overworld default when the bridge applies features. */
    public Set<String> dimensions() {
        return dimensions;
    }

    public static final class Builder {
        private final SlimefunItemId id;
        private SlimefunItemId oreBlockId;
        private String replaceBlockId = "minecraft:stone";
        private int veinSize = 4;
        private int countPerChunk = 8;
        private int minY = -64;
        private int maxY = 64;
        private final Set<String> biomes = new LinkedHashSet<>();
        private final Set<String> dimensions = new LinkedHashSet<>();

        private Builder(SlimefunItemId id) {
            this.id = Objects.requireNonNull(id, "id");
            this.oreBlockId = id;
        }

        public Builder oreBlock(SlimefunItemId oreBlockId) {
            this.oreBlockId = Objects.requireNonNull(oreBlockId, "oreBlockId");
            return this;
        }

        public Builder replaceBlock(String replaceBlockId) {
            Objects.requireNonNull(replaceBlockId, "replaceBlockId");
            if (replaceBlockId.isBlank()) {
                throw new IllegalArgumentException("replaceBlockId must not be blank");
            }
            this.replaceBlockId = replaceBlockId.trim();
            return this;
        }

        public Builder veinSize(int veinSize) {
            if (veinSize < 1) {
                throw new IllegalArgumentException("veinSize must be >= 1");
            }
            this.veinSize = veinSize;
            return this;
        }

        public Builder countPerChunk(int countPerChunk) {
            if (countPerChunk < 0) {
                throw new IllegalArgumentException("countPerChunk must be >= 0");
            }
            this.countPerChunk = countPerChunk;
            return this;
        }

        public Builder yRange(int minY, int maxY) {
            if (minY > maxY) {
                throw new IllegalArgumentException("minY must be <= maxY");
            }
            this.minY = minY;
            this.maxY = maxY;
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

        public OreFeatureDefinition build() {
            return new OreFeatureDefinition(
                    id,
                    oreBlockId,
                    replaceBlockId,
                    veinSize,
                    countPerChunk,
                    minY,
                    maxY,
                    biomes,
                    dimensions);
        }
    }
}
