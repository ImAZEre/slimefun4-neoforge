package io.github.imazere.slimefun.api.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.item.SlimefunItemId;

class WorldgenRegistryTest {
    @Test
    void registersOrePlantStructure() {
        WorldgenRegistry registry = new WorldgenRegistry();
        SlimefunItemId ore = SlimefunItemId.parse("mechanization:tin_ore");
        registry.registerOre(OreFeatureDefinition.builder(ore)
                .veinSize(6)
                .countPerChunk(10)
                .yRange(-40, 40)
                .build());
        registry.registerPlant(PlantFeatureDefinition.builder(SlimefunItemId.parse("exoticgarden:bush"))
                .triesPerChunk(3)
                .biome("minecraft:forest")
                .build());
        registry.registerStructure(StructureFeatureDefinition.builder(
                        SlimefunItemId.parse("exoticgarden:oak_tree"))
                .schematicId("exoticgarden:oak_tree_v1")
                .rarityWeight(5)
                .build());
        assertEquals(3, registry.size());
        assertTrue(registry.getOre(ore).isPresent());
    }
}
