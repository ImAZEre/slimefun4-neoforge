package io.github.imazere.slimefun.api.guide;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Guide category that lists Slimefun items (and optional nested subgroups).
 */
public final class ItemGroup {
    private final SlimefunItemId id;
    private final String displayName;
    private final SlimefunItemId parentId;
    private final List<SlimefunItemId> items;
    private final int tier;

    private ItemGroup(
            SlimefunItemId id,
            String displayName,
            SlimefunItemId parentId,
            List<SlimefunItemId> items,
            int tier) {
        this.id = Objects.requireNonNull(id, "id");
        this.displayName = Objects.requireNonNull(displayName, "displayName");
        if (displayName.isBlank()) {
            throw new IllegalArgumentException("displayName must not be blank");
        }
        this.parentId = parentId;
        this.items = List.copyOf(items);
        this.tier = tier;
    }

    public static Builder builder(SlimefunItemId id) {
        return new Builder(id);
    }

    public SlimefunItemId id() {
        return id;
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

    public int tier() {
        return tier;
    }

    public boolean isNested() {
        return parentId != null;
    }

    public static final class Builder {
        private final SlimefunItemId id;
        private String displayName;
        private SlimefunItemId parentId;
        private final List<SlimefunItemId> items = new ArrayList<>();
        private int tier = 0;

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

        public ItemGroup build() {
            return new ItemGroup(id, displayName, parentId, items, tier);
        }
    }
}
