package io.github.imazere.slimefun.api.guide;

import java.util.Objects;
import java.util.UUID;

/**
 * Facade bundling guide ItemGroups, Researches, player unlock progress, and world gates.
 */
public final class GuideIndex {
    private final ItemGroupRegistry itemGroups;
    private final ResearchRegistry researches;
    private final ResearchProgressStore progress;
    private final GuideWorldSettings worlds;

    public GuideIndex(
            ItemGroupRegistry itemGroups,
            ResearchRegistry researches,
            ResearchProgressStore progress) {
        this(itemGroups, researches, progress, new GuideWorldSettings());
    }

    public GuideIndex(
            ItemGroupRegistry itemGroups,
            ResearchRegistry researches,
            ResearchProgressStore progress,
            GuideWorldSettings worlds) {
        this.itemGroups = Objects.requireNonNull(itemGroups, "itemGroups");
        this.researches = Objects.requireNonNull(researches, "researches");
        this.progress = Objects.requireNonNull(progress, "progress");
        this.worlds = Objects.requireNonNull(worlds, "worlds");
    }

    public static GuideIndex createDefault() {
        return new GuideIndex(
                new ItemGroupRegistry(),
                new ResearchRegistry(),
                new ResearchProgressStore(),
                new GuideWorldSettings());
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

    public GuideWorldSettings worlds() {
        return worlds;
    }

    public GuideBookSession openBook(UUID playerId) {
        return new GuideBookSession(playerId, this, progress);
    }
}
