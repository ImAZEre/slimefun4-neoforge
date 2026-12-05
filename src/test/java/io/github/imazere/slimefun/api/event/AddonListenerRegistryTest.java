package io.github.imazere.slimefun.api.event;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.item.SlimefunItemId;

class AddonListenerRegistryTest {
    private static final UUID PLAYER = UUID.fromString("00000000-0000-0000-0000-000000000001");

    @Test
    void itemUseStopsAtFirstHandledListener() {
        AddonListenerRegistry registry = new AddonListenerRegistry();
        SlimefunItemId id = SlimefunItemId.parse("slimefun:bridge_dust");
        AtomicInteger calls = new AtomicInteger();

        registry.onItemUse(id, ctx -> {
            calls.incrementAndGet();
            return false;
        });
        registry.onItemUse(id, ctx -> {
            calls.incrementAndGet();
            return true;
        });
        registry.onItemUse(id, ctx -> {
            calls.incrementAndGet();
            return true;
        });

        ItemUseContext context = ItemUseContext.inAir(id, PLAYER, "tester", true);
        assertTrue(registry.dispatchItemUse(context));
        assertEquals(2, calls.get());
    }

    @Test
    void blockInteractDispatchesByBlockId() {
        AddonListenerRegistry registry = new AddonListenerRegistry();
        SlimefunItemId blockId = SlimefunItemId.parse("slimefun:bridge_marker");
        AtomicInteger hits = new AtomicInteger();

        registry.onBlockInteract(blockId, ctx -> {
            hits.incrementAndGet();
            assertEquals(blockId, ctx.blockId());
            assertEquals(1, ctx.x());
            return true;
        });

        BlockInteractContext context = new BlockInteractContext(
                blockId, PLAYER, "tester", 1, 2, 3, true, null);
        assertTrue(registry.dispatchBlockInteract(context));
        assertEquals(1, hits.get());
    }

    @Test
    void toolBreakTakesPriorityOverBlockBreak() {
        AddonListenerRegistry registry = new AddonListenerRegistry();
        SlimefunItemId tool = SlimefunItemId.parse("slimefun:bridge_dust");
        SlimefunItemId block = SlimefunItemId.parse("slimefun:bridge_marker");
        AtomicInteger toolHits = new AtomicInteger();
        AtomicInteger blockHits = new AtomicInteger();

        registry.onToolBreak(tool, ctx -> {
            toolHits.incrementAndGet();
            return true;
        });
        registry.onSlimefunBlockBreak(block, ctx -> {
            blockHits.incrementAndGet();
            return true;
        });

        BlockBreakContext context = new BlockBreakContext(
                PLAYER, "tester", 0, 64, 0, "slimefun:bridge_marker", block, tool);
        assertTrue(registry.dispatchBlockBreak(context));
        assertEquals(1, toolHits.get());
        assertEquals(0, blockHits.get());
    }

    @Test
    void slimefunBlockBreakFiresWithoutTool() {
        AddonListenerRegistry registry = new AddonListenerRegistry();
        SlimefunItemId block = SlimefunItemId.parse("slimefun:bridge_marker");
        AtomicInteger hits = new AtomicInteger();
        registry.onSlimefunBlockBreak(block, ctx -> {
            hits.incrementAndGet();
            return false;
        });

        BlockBreakContext context = new BlockBreakContext(
                PLAYER, "tester", 0, 64, 0, "slimefun:bridge_marker", block, null);
        assertFalse(registry.dispatchBlockBreak(context));
        assertEquals(1, hits.get());
    }
}
