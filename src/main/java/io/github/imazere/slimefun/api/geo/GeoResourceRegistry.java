package io.github.imazere.slimefun.api.geo;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Registers default GEO resources from upstream {@code GEOResourcesSetup}.
 *
 * <p>Salt / uranium / oil load upstream biome-map JSON; nether ice uses dimension defaults.
 */
public final class GeoResourceRegistry {
    private final Map<String, GeoResource> resources = new LinkedHashMap<>();

    public synchronized GeoResource register(GeoResource resource) {
        Objects.requireNonNull(resource, "resource");
        if (resources.containsKey(resource.key())) {
            throw new IllegalStateException("GEO resource already registered: " + resource.key());
        }
        resources.put(resource.key(), resource);
        return resource;
    }

    public synchronized Optional<GeoResource> get(String key) {
        return Optional.ofNullable(resources.get(Objects.requireNonNull(key, "key")));
    }

    public synchronized Collection<GeoResource> all() {
        return Collections.unmodifiableCollection(resources.values());
    }

    public synchronized Collection<GeoResource> geoMinerResources() {
        return resources.values().stream().filter(GeoResource::obtainableFromGeoMiner).toList();
    }

    public synchronized int size() {
        return resources.size();
    }

    /** Seeds salt / nether ice / uranium / oil with upstream AbstractResource defaults + biome maps. */
    public static GeoResourceRegistry createDefault() {
        GeoResourceRegistry registry = new GeoResourceRegistry();
        registry.register(new GeoResource(
                "salt",
                "Salt",
                SlimefunItemId.parse("slimefun:salt"),
                18,
                true,
                6,
                8,
                0,
                BiomeMap.loadClasspath("data/slimefun/biome-maps/salt_v1.18.json")));
        registry.register(new GeoResource(
                "nether_ice",
                "Nether Ice",
                SlimefunItemId.parse("slimefun:nether_ice"),
                6,
                true,
                0,
                32,
                0));
        registry.register(new GeoResource(
                "uranium",
                "Small Chunks of Uranium",
                SlimefunItemId.parse("slimefun:small_uranium"),
                2,
                true,
                4,
                0,
                0,
                BiomeMap.loadClasspath("data/slimefun/biome-maps/uranium_v1.18.json")));
        // Oil is pump-only (obtainableFromGEOMiner = false).
        registry.register(new GeoResource(
                "oil",
                "Oil",
                SlimefunItemId.parse("slimefun:bucket_of_oil"),
                8,
                false,
                10,
                0,
                0,
                BiomeMap.loadClasspath("data/slimefun/biome-maps/oil_v1.18.json")));
        return registry;
    }
}
