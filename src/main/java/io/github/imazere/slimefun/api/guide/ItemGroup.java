package io.github.imazere.slimefun.api.guide;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Guide category that lists Slimefun items (and optional nested subgroups).
 *
 * <p>Supports upstream-style locked parents (must fully research parent groups) and seasonal
 * visibility by calendar month.
 */
public final class ItemGroup {
    private final SlimefunItemId id;
    private final String displayName;
    private final SlimefunItemId parentId;
    private final List<SlimefunItemId> items;
    private final List<SlimefunItemId> lockedParents;
    private final int tier;
    private final Integer seasonMonth;

    private ItemGroup(
            SlimefunItemId id,
            String displayName,
            SlimefunItemId parentId,
            List<SlimefunItemId> items,
            List<SlimefunItemId> lockedParents,
            int tier,
            Integer seasonMonth) {
        this.id = Objects.requireNonNull(id, "id");
        this.displayName = Objects.requireNonNull(displayName, "displayName");
        if (displayName.isBlank()) {
            throw new IllegalArgumentException("displayName must not be blank");
        }
        this.parentId = parentId;
        this.items = List.copyOf(items);
        this.lockedParents = List.copyOf(lockedParents);
        this.tier = tier;
        this.seasonMonth = seasonMonth;
    }

    public static Builder builder(SlimefunItemId id) {
        return new Builder(id);
    }

    public SlimefunItemId id() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String displayName() {
        return displayName;
    }

    public Optional<SlimefunItemId> parentId() {
        return Optional.ofNullable(parentId);
    }

    public List<SlimefunItemId> items() {
        return items;
    }

    /** Parent groups that must be fully researched before this group opens (survival). */
    public List<SlimefunItemId> lockedParents() {
        return lockedParents;
    }

    public boolean isLockedGroup() {
        return !lockedParents.isEmpty();
    }

    public int tier() {
        return tier;
    }

    public boolean isNested() {
        return parentId != null;
    }

    /** Calendar month 1–12 when this group is accessible; empty = always. */
    public OptionalInt seasonMonth() {
        return seasonMonth == null ? OptionalInt.empty() : OptionalInt.of(seasonMonth);
    }

    public static final class Builder {
        private final SlimefunItemId id;
        private String displayName;
        private SlimefunItemId parentId;
        private final List<SlimefunItemId> items = new ArrayList<>();
        private final List<SlimefunItemId> lockedParents = new ArrayList<>();
        private int tier = 0;
        private Integer seasonMonth;

        private Builder(SlimefunItemId id) {
            this.id = Objects.requireNonNull(id, "id");
            this.displayName = id.path();
        }

        public Builder displayName(String displayName) {
            this.displayName = Objects.requireNonNull(displayName, "displayName");
            return this;
        }

        public Builder parent(SlimefunItemId parentId) {
            this.parentId = Objects.requireNonNull(parentId, "parentId");
            return this;
        }

        public Builder tier(int tier) {
            if (tier < 0) {
                throw new IllegalArgumentException("tier must be >= 0");
            }
            this.tier = tier;
            return this;
        }

        public Builder item(SlimefunItemId itemId) {
            items.add(Objects.requireNonNull(itemId, "itemId"));
            return this;
        }

        public Builder items(SlimefunItemId... itemIds) {
            Objects.requireNonNull(itemIds, "itemIds");
            for (SlimefunItemId itemId : itemIds) {
                item(itemId);
            }
            return this;
        }

        public Builder lockedParent(SlimefunItemId parentGroupId) {
            lockedParents.add(Objects.requireNonNull(parentGroupId, "parentGroupId"));
            return this;
        }

        public Builder lockedParents(SlimefunItemId... parentGroupIds) {
            Objects.requireNonNull(parentGroupIds, "parentGroupIds");
            for (SlimefunItemId parentGroupId : parentGroupIds) {
                lockedParent(parentGroupId);
            }
            return this;
        }

        /** Restrict visibility to a calendar month (1–12). */
        public Builder seasonMonth(int month) {
            if (month < 1 || month > 12) {
                throw new IllegalArgumentException("seasonMonth must be 1–12");
            }
            this.seasonMonth = month;
            return this;
        }

        public ItemGroup build() {
            return new ItemGroup(id, displayName, parentId, items, lockedParents, tier, seasonMonth);
        }
    }
}
