package io.github.imazere.slimefun.api.geo;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * Per-chunk GEO supply table (upstream GPS resource manager supplies after a GEO scan).
 */
public final class ChunkGeoSupplies {
    public record ChunkKey(String dimension, int chunkX, int chunkZ) {
        public ChunkKey {
            Objects.requireNonNull(dimension, "dimension");
        }
    }

    private final Map<ChunkKey, Map<String, Integer>> supplies = new LinkedHashMap<>();
    private final Map<ChunkKey, Boolean> scanned = new LinkedHashMap<>();
    private final Map<ChunkKey, String> biomes = new LinkedHashMap<>();

    public synchronized void markScanned(
            ChunkKey chunk, GeoResourceRegistry registry, GeoResource.Dimension dimension) {
        markScanned(chunk, registry, dimension, Optional.empty());
    }

    public synchronized void markScanned(
            ChunkKey chunk,
            GeoResourceRegistry registry,
            GeoResource.Dimension dimension,
            Optional<String> biomeId) {
        Objects.requireNonNull(chunk, "chunk");
        Objects.requireNonNull(registry, "registry");
        Objects.requireNonNull(dimension, "dimension");
        Objects.requireNonNull(biomeId, "biomeId");
        Map<String, Integer> table = supplies.computeIfAbsent(chunk, k -> new LinkedHashMap<>());
        for (GeoResource resource : registry.all()) {
            table.putIfAbsent(resource.key(), resource.supplyFor(dimension, biomeId));
        }
        scanned.put(chunk, true);
        biomeId.ifPresent(id -> biomes.put(chunk, id));
    }

    public synchronized Optional<String> biome(ChunkKey chunk) {
        return Optional.ofNullable(biomes.get(Objects.requireNonNull(chunk, "chunk")));
    }

    public synchronized boolean isScanned(ChunkKey chunk) {
        return scanned.getOrDefault(Objects.requireNonNull(chunk, "chunk"), false);
    }

    public synchronized OptionalInt get(ChunkKey chunk, String resourceKey) {
        Objects.requireNonNull(chunk, "chunk");
        Objects.requireNonNull(resourceKey, "resourceKey");
        if (!isScanned(chunk)) {
            return OptionalInt.empty();
        }
        Map<String, Integer> table = supplies.get(chunk);
        if (table == null || !table.containsKey(resourceKey)) {
            return OptionalInt.of(0);
        }
        return OptionalInt.of(table.get(resourceKey));
    }

    public synchronized void set(ChunkKey chunk, String resourceKey, int amount) {
        Objects.requireNonNull(chunk, "chunk");
        Objects.requireNonNull(resourceKey, "resourceKey");
        if (amount < 0) {
            throw new IllegalArgumentException("amount must be >= 0");
        }
        Map<String, Integer> table = supplies.computeIfAbsent(chunk, k -> new LinkedHashMap<>());
        table.put(resourceKey, amount);
        scanned.putIfAbsent(chunk, true);
    }

    public synchronized boolean consumeOne(ChunkKey chunk, String resourceKey) {
        OptionalInt current = get(chunk, resourceKey);
        if (current.isEmpty() || current.getAsInt() <= 0) {
            return false;
        }
        set(chunk, resourceKey, current.getAsInt() - 1);
        return true;
    }
}
