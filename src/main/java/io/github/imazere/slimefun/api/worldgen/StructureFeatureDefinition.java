package io.github.imazere.slimefun.api.worldgen;

import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Named structure / schematic placement request (trees, ruins, reactors).
 *
 * <p>The worldgen bridge resolves {@code schematicId} via the server {@code StructureTemplate}
 * manager when present; otherwise it places {@link #placeBlockId()} as a single-block marker when
 * set. Biome entries may be exact ids or {@code #tag} references (see {@link BiomeFilter}).
 */
public final class StructureFeatureDefinition {
    private final SlimefunItemId id;
    private final String schematicId;
    private final String placeBlockId;
    private final int rarityWeight;
    private final int minY;
    private final int maxY;
    private final Set<String> biomes;
    private final Set<String> dimensions;

    private StructureFeatureDefinition(
            SlimefunItemId id,
            String schematicId,
            String placeBlockId,
            int rarityWeight,
            int minY,
            int maxY,
            Set<String> biomes,
            Set<String> dimensions) {
        this.id = Objects.requireNonNull(id, "id");
        Objects.requireNonNull(schematicId, "schematicId");
        if (schematicId.isBlank()) {
            throw new IllegalArgumentException("schematicId must not be blank");
        }
        this.schematicId = schematicId.trim();
        this.placeBlockId =
                placeBlockId == null || placeBlockId.isBlank() ? null : placeBlockId.trim();
        if (rarityWeight < 1) {
            throw new IllegalArgumentException("rarityWeight must be >= 1");
        }
        if (minY > maxY) {
            throw new IllegalArgumentException("minY must be <= maxY");
        }
        this.rarityWeight = rarityWeight;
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

    public String schematicId() {
        return schematicId;
    }

    /** Optional single-block fallback when no structure template is loaded. */
    public Optional<String> placeBlockId() {
        return Optional.ofNullable(placeBlockId);
    }

    public int rarityWeight() {
        return rarityWeight;
    }

    public int minY() {
        return minY;
    }

    public int maxY() {
        return maxY;
    }

    public Set<String> biomes() {
        return biomes;
    }

    public Set<String> dimensions() {
        return dimensions;
    }

    public static final class Builder {
        private final SlimefunItemId id;
        private String schematicId;
        private String placeBlockId;
        private int rarityWeight = 10;
        private int minY = 40;
        private int maxY = 120;
        private final Set<String> biomes = new LinkedHashSet<>();
        private final Set<String> dimensions = new LinkedHashSet<>();

        private Builder(SlimefunItemId id) {
            this.id = Objects.requireNonNull(id, "id");
            this.schematicId = id.toString();
        }

        public Builder schematicId(String schematicId) {
            Objects.requireNonNull(schematicId, "schematicId");
            if (schematicId.isBlank()) {
                throw new IllegalArgumentException("schematicId must not be blank");
            }
            this.schematicId = schematicId.trim();
            return this;
        }

        public Builder placeBlock(String placeBlockId) {
            Objects.requireNonNull(placeBlockId, "placeBlockId");
            if (placeBlockId.isBlank()) {
                throw new IllegalArgumentException("placeBlockId must not be blank");
            }
            this.placeBlockId = placeBlockId.trim();
            return this;
        }

        public Builder rarityWeight(int rarityWeight) {
            if (rarityWeight < 1) {
                throw new IllegalArgumentException("rarityWeight must be >= 1");
            }
            this.rarityWeight = rarityWeight;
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

        public StructureFeatureDefinition build() {
            return new StructureFeatureDefinition(
                    id, schematicId, placeBlockId, rarityWeight, minY, maxY, biomes, dimensions);
        }
    }
}
