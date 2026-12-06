package io.github.imazere.slimefun.api.multiblock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.item.SlimefunItemId;

class MultiblockMatcherTest {
    @Test
    void matchesFixedVerticalPattern() {
        SlimefunItemId id = SlimefunItemId.parse("slimefun:bridge_marker");
        MultiblockDefinition definition = MultiblockDefinition.builder(id)
                .displayName("Pedestal")
                .pattern(MultiblockPattern.builder()
                        .origin(StructureBlockMatcher.slimefun(id))
                        .at(0, -1, 0, StructureBlockMatcher.vanilla("minecraft:iron_block"))
                        .rotatable(false)
                        .build())
                .build();

        MapWorld world = new MapWorld();
        world.put(0, 5, 0, "slimefun:bridge_marker");
        world.put(0, 4, 0, "minecraft:iron_block");

        Optional<MatchedMultiblock> matched = MultiblockMatcher.match(definition, world, 0, 5, 0);
        assertTrue(matched.isPresent());
        assertEquals(StructureFacing.NORTH, matched.get().facing());

        world.put(0, 4, 0, "minecraft:stone");
        assertTrue(MultiblockMatcher.match(definition, world, 0, 5, 0).isEmpty());
    }

    @Test
    void rotatablePatternMatchesEast() {
        SlimefunItemId id = SlimefunItemId.parse("slimefun:demo");
        MultiblockDefinition definition = MultiblockDefinition.builder(id)
                .pattern(MultiblockPattern.builder()
                        .origin(StructureBlockMatcher.slimefun(id))
                        .at(1, 0, 0, StructureBlockMatcher.vanilla("minecraft:iron_block"))
                        .rotatable(true)
                        .build())
                .build();

        MapWorld world = new MapWorld();
        world.put(10, 64, 10, "slimefun:demo");
        // EAST rotates (1,0,0) -> (0,0,1)
        world.put(10, 64, 11, "minecraft:iron_block");

        Optional<MatchedMultiblock> matched = MultiblockMatcher.match(definition, world, 10, 64, 10);
        assertTrue(matched.isPresent());
        assertEquals(StructureFacing.EAST, matched.get().facing());
    }

    @Test
    void registryMatchAtDispatchesHandler() {
        MultiblockRegistry registry = new MultiblockRegistry();
        SlimefunItemId id = SlimefunItemId.parse("slimefun:bridge_marker");
        AtomicInteger activations = new AtomicInteger();
        registry.register(MultiblockDefinition.builder(id)
                .pattern(MultiblockPattern.builder()
                        .origin(StructureBlockMatcher.slimefun(id))
                        .at(0, -1, 0, StructureBlockMatcher.vanilla("minecraft:iron_block"))
                        .rotatable(false)
                        .build())
                .handler(interaction -> {
                    activations.incrementAndGet();
                    return true;
                })
                .build());

        MapWorld world = new MapWorld();
        world.put(1, 2, 3, "slimefun:bridge_marker");
        world.put(1, 1, 3, "minecraft:iron_block");

        MatchedMultiblock matched =
                registry.matchAt(world, 1, 2, 3, "slimefun:bridge_marker").orElseThrow();
        assertTrue(matched.definition().handler().onInteract(new MultiblockInteraction(
                matched, java.util.UUID.randomUUID(), "tester", true)));
        assertEquals(1, activations.get());
        assertFalse(registry.matchAt(world, 1, 2, 3, "minecraft:dirt").isPresent());

        io.github.imazere.slimefun.api.item.SlimefunItemId catalyst =
                new io.github.imazere.slimefun.api.item.SlimefunItemId("slimefun", "ancient_altar_catalyst");
        MultiblockInteraction withHeld =
                new MultiblockInteraction(matched, java.util.UUID.randomUUID(), "tester", true, catalyst);
        assertEquals(catalyst, withHeld.heldItemId().orElseThrow());
        assertTrue(new MultiblockInteraction(matched, java.util.UUID.randomUUID(), "tester", true)
                .heldItemId()
                .isEmpty());
    }

    private static final class MapWorld implements StructureWorldView {
        private final Map<String, String> blocks = new HashMap<>();

        void put(int x, int y, int z, String id) {
            blocks.put(x + "," + y + "," + z, id);
        }

        @Override
        public Optional<String> blockIdAt(int x, int y, int z) {
            return Optional.ofNullable(blocks.get(x + "," + y + "," + z));
        }
    }
}
