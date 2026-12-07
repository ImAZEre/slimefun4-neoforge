package io.github.imazere.slimefun.api.guide;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.item.SlimefunItem;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

class GuideBookSessionTest {
    private GuideIndex guide;
    private GuideBookSession session;
    private SlimefunItemId rootId;
    private SlimefunItemId childId;
    private SlimefunItemId pick;
    private SlimefunItemId dust;
    private SlimefunItemId researchId;

    @BeforeEach
    void setUp() {
        guide = GuideIndex.createDefault();
        rootId = SlimefunItemId.parse("slimefun:basic");
        childId = SlimefunItemId.parse("slimefun:basic_tools");
        pick = SlimefunItemId.parse("slimefun:pickaxe");
        dust = SlimefunItemId.parse("slimefun:bridge_dust");
        researchId = SlimefunItemId.parse("slimefun:research_tools");

        guide.itemGroups().register(ItemGroup.builder(rootId).displayName("Basic").tier(1).build());
        guide.itemGroups()
                .register(ItemGroup.builder(childId)
                        .displayName("Tools")
                        .parent(rootId)
                        .item(pick)
                        .build());
        guide.researches()
                .register(Research.builder(researchId)
                        .displayName("Tools I")
                        .cost(5)
                        .unlock(pick)
                        .build());

        session = guide.openBook(UUID.randomUUID());
    }

    @Test
    void mainMenuShowsRootsOnlyAndPaginates() {
        session.openHome();
        assertEquals(GuidePageType.HOME, session.pageType());
        assertEquals(1, session.visibleGroups().size());
        assertEquals(rootId, session.visibleGroups().get(0).id());
        assertEquals(1, session.pageCount(36));
        assertEquals(2, session.pageCount(37));
    }

    @Test
    void historyRestoresFocusAndSearch() {
        session.openGroup(rootId);
        session.openSearch("pick");
        assertEquals(GuidePageType.SEARCH, session.pageType());
        assertEquals("pick", session.searchTerm().orElseThrow());
        assertTrue(session.back());
        assertEquals(GuidePageType.GROUP, session.pageType());
        assertEquals(rootId, session.focusId().orElseThrow());
        assertTrue(session.back());
        assertEquals(GuidePageType.HOME, session.pageType());
    }

    @Test
    void survivalGatesItemsUntilResearchUnlock() {
        assertFalse(session.canAccessItem(pick));
        assertEquals(5, session.unlockItem(pick, 10));
        assertTrue(session.canAccessItem(pick));
        session.setMode(GuideMode.CHEAT);
        // Already unlocked; cheat also bypasses gates for other locked items.
        SlimefunItemId other = SlimefunItemId.parse("slimefun:other");
        guide.researches()
                .register(Research.builder(SlimefunItemId.parse("slimefun:research_other"))
                        .displayName("Other")
                        .cost(1)
                        .unlock(other)
                        .build());
        assertTrue(session.canAccessItem(other));
    }

    @Test
    void searchMatchesDisplayNameAndId() {
        session.openSearch("Pick");
        List<SlimefunItemId> hits = session.searchItemIds(List.of(
                new SlimefunItem(pick, "Super Pickaxe"),
                new SlimefunItem(dust, "Bridge Dust")));
        assertEquals(List.of(pick), hits);
        session.openSearch("bridge_dust");
        hits = session.searchItemIds(List.of(
                new SlimefunItem(pick, "Super Pickaxe"),
                new SlimefunItem(dust, "Bridge Dust")));
        assertEquals(List.of(dust), hits);
    }

    @Test
    void settingsAndModeTogglePersistOnSession() {
        session.openSettings();
        assertEquals(GuidePageType.SETTINGS, session.pageType());
        session.setMode(GuideMode.CHEAT);
        session.setFireworks(false);
        session.setLearningAnimation(false);
        assertTrue(session.mode().isCheat());
        assertFalse(session.fireworks());
        assertFalse(session.learningAnimation());
    }
}
