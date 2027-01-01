package io.github.imazere.slimefun.api.catalog.gameplay;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.event.ItemUseContext;
import io.github.imazere.slimefun.api.geo.ChunkGeoSupplies;
import io.github.imazere.slimefun.api.geo.GeoResource;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Marks chunk GEO supplies scanned when using portable / GPS geo scanners.
 */
public final class GeoScanBindings {
    private static final java.util.Set<SlimefunApi> REGISTERED =
            java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());

    private GeoScanBindings() {}

    public static void register(SlimefunApi api) {
        synchronized (GeoScanBindings.class) {
            if (!REGISTERED.add(api)) {
                return;
            }
            registerScanner(api, "portable_geo_scanner");
            registerScanner(api, "gps_geo_scanner");
        }
    }

    private static void registerScanner(SlimefunApi api, String path) {
        SlimefunItemId id = SlimefunItemId.parse("slimefun:" + path);
        api.listeners().onItemUse(id, context -> scan(api, context));
    }

    private static boolean scan(SlimefunApi api, ItemUseContext context) {
        int x = context.targetX().orElse(0);
        int z = context.targetZ().orElse(0);
        String dimension = "minecraft:overworld";
        ChunkGeoSupplies.ChunkKey chunk =
                new ChunkGeoSupplies.ChunkKey(dimension, x >> 4, z >> 4);
        // Biome id is filled by NeoForge geo-scan bridge when available; logical path uses defaults.
        api.geoSupplies()
                .markScanned(chunk, api.geo(), GeoResource.Dimension.OVERWORLD, java.util.Optional.empty());
        return true;
    }

    /** Marks a chunk scanned with an explicit biome id (NeoForge GPS / portable scanner). */
    public static void scanChunk(
            SlimefunApi api,
            String dimension,
            int blockX,
            int blockZ,
            GeoResource.Dimension geoDimension,
            java.util.Optional<String> biomeId) {
        ChunkGeoSupplies.ChunkKey chunk =
                new ChunkGeoSupplies.ChunkKey(dimension, blockX >> 4, blockZ >> 4);
        api.geoSupplies().markScanned(chunk, api.geo(), geoDimension, biomeId);
    }
}
