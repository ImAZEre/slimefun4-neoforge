package io.github.imazere.slimefun.api.guide;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.item.SlimefunItemId;

class ResearchProgressPersistenceTest {
    @Test
    void snapshotRoundTripAndChangeListener() {
        ResearchProgressStore store = new ResearchProgressStore();
        AtomicInteger changes = new AtomicInteger();
        store.setChangeListener(changes::incrementAndGet);

        UUID player = UUID.randomUUID();
        SlimefunItemId research = SlimefunItemId.parse("slimefun:research_a");
        store.of(player).grant(research);
        assertEquals(1, changes.get());

        var snapshot = store.snapshot();
        assertEquals(Set.of(research), snapshot.get(player));

        ResearchProgressStore restored = new ResearchProgressStore();
        restored.loadSnapshot(snapshot);
        assertTrue(restored.of(player).isUnlocked(research));
        assertEquals(1, restored.playerCount());
    }
}
