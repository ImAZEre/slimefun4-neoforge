package io.github.imazere.slimefun.api.guide;

import java.util.Objects;
import java.util.UUID;

/**
 * Facade bundling guide ItemGroups, Researches, and player unlock progress.
 */
public final class GuideIndex {
    private final ItemGroupRegistry itemGroups;
    private final ResearchRegistry researches;
    private final ResearchProgressStore progress;

    public GuideIndex(
            ItemGroupRegistry itemGroups,
            ResearchRegistry researches,
            ResearchProgressStore progress) {
        this.itemGroups = Objects.requireNonNull(itemGroups, "itemGroups");
        this.researches = Objects.requireNonNull(researches, "researches");
        this.progress = Objects.requireNonNull(progress, "progress");
    }

    public static GuideIndex createDefault() {
        return new GuideIndex(
                new ItemGroupRegistry(), new ResearchRegistry(), new ResearchProgressStore());
    }

    public ItemGroupRegistry itemGroups() {
        return itemGroups;
    }

    public ResearchRegistry researches() {
        return researches;
    }

    public ResearchProgressStore progress() {
        return progress;
    }

    public GuideBookSession openBook(UUID playerId) {
        return new GuideBookSession(playerId, this, progress);
    }
}
