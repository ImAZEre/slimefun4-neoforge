package io.github.imazere.slimefun.api.guide;

import java.util.Objects;
import java.util.UUID;

/**
 * Facade bundling guide ItemGroups, Researches, player unlock progress, and world gates.
 */
public final class GuideIndex {
    private final ItemGroupRegistry itemGroups;
    private final FlexItemGroupRegistry flexGroups;
    private final ResearchRegistry researches;
    private final ResearchProgressStore progress;
    private final GuideWorldSettings worlds;

    public GuideIndex(
            ItemGroupRegistry itemGroups,
            ResearchRegistry researches,
            ResearchProgressStore progress) {
        this(itemGroups, new FlexItemGroupRegistry(), researches, progress, new GuideWorldSettings());
    }

    public GuideIndex(
            ItemGroupRegistry itemGroups,
            ResearchRegistry researches,
            ResearchProgressStore progress,
            GuideWorldSettings worlds) {
        this(itemGroups, new FlexItemGroupRegistry(), researches, progress, worlds);
    }

    public GuideIndex(
            ItemGroupRegistry itemGroups,
            FlexItemGroupRegistry flexGroups,
            ResearchRegistry researches,
            ResearchProgressStore progress,
            GuideWorldSettings worlds) {
        this.itemGroups = Objects.requireNonNull(itemGroups, "itemGroups");
        this.flexGroups = Objects.requireNonNull(flexGroups, "flexGroups");
        this.researches = Objects.requireNonNull(researches, "researches");
        this.progress = Objects.requireNonNull(progress, "progress");
        this.worlds = Objects.requireNonNull(worlds, "worlds");
    }

    public static GuideIndex createDefault() {
        return new GuideIndex(
                new ItemGroupRegistry(),
                new FlexItemGroupRegistry(),
                new ResearchRegistry(),
                new ResearchProgressStore(),
                new GuideWorldSettings());
    }

    /** Seeds contributors / languages flex shells into the home group list (call from catalog init). */
    public void registerDefaultFlexGroups() {
        FlexItemGroup contributors = new FlexItemGroup(
                io.github.imazere.slimefun.api.item.SlimefunItemId.parse("slimefun:flex_contributors"),
                "Contributors",
                98,
                (playerId, mode) -> {});
        FlexItemGroup languages = new FlexItemGroup(
                io.github.imazere.slimefun.api.item.SlimefunItemId.parse("slimefun:flex_languages"),
                "Languages",
                99,
                (playerId, mode) -> {});
        if (flexGroups.get(contributors.id()).isEmpty()) {
            flexGroups.register(contributors);
            itemGroups.register(contributors.asDisplayGroup());
        }
        if (flexGroups.get(languages.id()).isEmpty()) {
            flexGroups.register(languages);
            itemGroups.register(languages.asDisplayGroup());
        }
    }

    public ItemGroupRegistry itemGroups() {
        return itemGroups;
    }

    public FlexItemGroupRegistry flexGroups() {
        return flexGroups;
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
