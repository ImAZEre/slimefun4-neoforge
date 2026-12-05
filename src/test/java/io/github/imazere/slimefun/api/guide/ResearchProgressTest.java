package io.github.imazere.slimefun.api.guide;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.item.SlimefunItemId;

class ResearchProgressTest {
    @Test
    void unlockSpendsXpAndGatesItems() {
        GuideIndex guide = GuideIndex.createDefault();
        SlimefunItemId researchId = SlimefunItemId.parse("slimefun:research_tools");
        SlimefunItemId pick = SlimefunItemId.parse("slimefun:pickaxe");
        guide.researches()
                .register(Research.builder(researchId)
                        .displayName("Tools I")
                        .cost(5)
                        .unlock(pick)
                        .build());

        UUID player = UUID.randomUUID();
        GuideBookSession session = guide.openBook(player);
        assertFalse(session.canAccessItem(pick));

        session.openResearch(researchId);
        assertEquals(0, session.unlockFocused(3));
        assertEquals(5, session.unlockFocused(10));
        assertTrue(session.isResearchUnlocked(researchId));
        assertTrue(session.canAccessItem(pick));
        assertEquals(1, guide.progress().of(player).unlockedResearches().size());
    }
}
