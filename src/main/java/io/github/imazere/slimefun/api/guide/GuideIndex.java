package io.github.imazere.slimefun.api.guide;

import java.util.Objects;

/**
 * Facade bundling guide ItemGroups and Researches for addons.
 */
public final class GuideIndex {
    private final ItemGroupRegistry itemGroups;
    private final ResearchRegistry researches;

    public GuideIndex(ItemGroupRegistry itemGroups, ResearchRegistry researches) {
        this.itemGroups = Objects.requireNonNull(itemGroups, "itemGroups");
        this.researches = Objects.requireNonNull(researches, "researches");
    }

    public static GuideIndex createDefault() {
        return new GuideIndex(new ItemGroupRegistry(), new ResearchRegistry());
    }

    public ItemGroupRegistry itemGroups() {
        return itemGroups;
    }

    public ResearchRegistry researches() {
        return researches;
    }
}
