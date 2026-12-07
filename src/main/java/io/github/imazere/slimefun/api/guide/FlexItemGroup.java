package io.github.imazere.slimefun.api.guide;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiConsumer;

import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Upstream-style {@code FlexItemGroup}: a guide category that cannot hold items and instead runs a
 * custom {@link #open(UUID, GuideMode)} handler when selected.
 */
public final class FlexItemGroup {
    private final SlimefunItemId id;
    private final String displayName;
    private final int tier;
    private final BiConsumer<UUID, GuideMode> opener;

    public FlexItemGroup(
            SlimefunItemId id, String displayName, int tier, BiConsumer<UUID, GuideMode> opener) {
        this.id = Objects.requireNonNull(id, "id");
        this.displayName = Objects.requireNonNull(displayName, "displayName");
        if (displayName.isBlank()) {
            throw new IllegalArgumentException("displayName must not be blank");
        }
        if (tier < 0) {
            throw new IllegalArgumentException("tier must be >= 0");
        }
        this.tier = tier;
        this.opener = Objects.requireNonNull(opener, "opener");
    }

    public SlimefunItemId id() {
        return id;
    }

    public String displayName() {
        return displayName;
    }

    public int tier() {
        return tier;
    }

    /** Invokes the custom open action (upstream {@code FlexItemGroup#open}). */
    public void open(UUID playerId, GuideMode mode) {
        opener.accept(Objects.requireNonNull(playerId, "playerId"), Objects.requireNonNull(mode, "mode"));
    }

    /** Builds a display-only {@link ItemGroup} shell so flex groups appear in the home list. */
    public ItemGroup asDisplayGroup() {
        return ItemGroup.builder(id).displayName(displayName).tier(tier).build();
    }

    public static Optional<FlexItemGroup> contributors(Runnable openContributors) {
        Objects.requireNonNull(openContributors, "openContributors");
        return Optional.of(new FlexItemGroup(
                SlimefunItemId.parse("slimefun:flex_contributors"),
                "Contributors",
                100,
                (playerId, mode) -> openContributors.run()));
    }
}
