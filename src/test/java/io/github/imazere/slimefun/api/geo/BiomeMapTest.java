package io.github.imazere.slimefun.api.geo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.SlimefunApi;

class BiomeMapTest {
    @Test
    void loadsSaltOceanSupplyFromClasspath() {
        BiomeMap map = BiomeMap.loadClasspath("data/slimefun/biome-maps/salt_v1.18.json");
        assertEquals(60, map.getOrDefault("minecraft:ocean", -1));
        assertEquals(20, map.getOrDefault("minecraft:swamp", -1));
    }

    @Test
    void defaultRegistryUsesBiomeMaps() {
        SlimefunApi api = SlimefunApi.createDefault();
        GeoResource salt = api.geo().get("salt").orElseThrow();
        assertTrue(salt.biomeMap().size() > 0);
        assertEquals(
                60,
                salt.supplyFor(
                        GeoResource.Dimension.OVERWORLD, java.util.Optional.of("minecraft:ocean")));
        assertEquals(
                6,
                salt.supplyFor(
                        GeoResource.Dimension.OVERWORLD, java.util.Optional.of("minecraft:plains")));
    }
}
