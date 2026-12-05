package io.github.imazere.slimefun.api.guide;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.item.SlimefunItemId;

class GuideIndexTest {
    @Test
    void registersNestedGroupsAndResearch() {
        GuideIndex guide = GuideIndex.createDefault();
        SlimefunItemId rootId = SlimefunItemId.parse("slimefun:basic");
        SlimefunItemId childId = SlimefunItemId.parse("slimefun:basic_tools");
        SlimefunItemId pick = SlimefunItemId.parse("slimefun:pickaxe");

        guide.itemGroups()
                .register(ItemGroup.builder(rootId).displayName("Basic").build());
        guide.itemGroups()
                .register(ItemGroup.builder(childId)
                        .displayName("Tools")
                        .parent(rootId)
                        .item(pick)
                        .build());

        assertEquals(1, guide.itemGroups().roots().size());
        assertEquals(1, guide.itemGroups().childrenOf(rootId).size());
        assertEquals(pick, guide.itemGroups().get(childId).orElseThrow().items().get(0));

        SlimefunItemId researchId = SlimefunItemId.parse("slimefun:research_tools");
        guide.researches()
                .register(Research.builder(researchId)
                        .displayName("Tools I")
                        .cost(5)
                        .unlock(pick)
                        .build());
        assertTrue(guide.researches().byUnlockedItem(pick).isPresent());
        assertEquals(5, guide.researches().byUnlockedItem(pick).orElseThrow().cost());
    }
}
