package io.github.imazere.slimefun.api.worldgen;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;

import org.junit.jupiter.api.Test;

class BiomeFilterTest {
    @Test
    void emptyAllowsAll() {
        assertTrue(BiomeFilter.matches(Set.of(), "minecraft:plains", Set.of()));
    }

    @Test
    void exactBiomeMatch() {
        assertTrue(BiomeFilter.matches(Set.of("minecraft:plains"), "minecraft:plains", Set.of()));
        assertFalse(BiomeFilter.matches(Set.of("minecraft:plains"), "minecraft:desert", Set.of()));
    }

    @Test
    void tagMatchUsesResolvedTags() {
        assertTrue(BiomeFilter.matches(
                Set.of("#minecraft:is_forest"),
                "minecraft:birch_forest",
                Set.of("#minecraft:is_forest")));
        assertFalse(BiomeFilter.matches(
                Set.of("#minecraft:is_forest"), "minecraft:plains", Set.of("#minecraft:is_overworld")));
    }
}
