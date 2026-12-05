package io.github.imazere.slimefun.api.guide;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Stub research unlock: XP/level cost and the item ids it unlocks.
 */
public final class Research {
    private final SlimefunItemId id;
    private final String displayName;
    private final int cost;
    private final List<SlimefunItemId> unlockedItems;

    private Research(
            SlimefunItemId id, String displayName, int cost, List<SlimefunItemId> unlockedItems) {
        this.id = Objects.requireNonNull(id, "id");
        this.displayName = Objects.requireNonNull(displayName, "displayName");
        if (displayName.isBlank()) {
            throw new IllegalArgumentException("displayName must not be blank");
        }
        if (cost < 0) {
            throw new IllegalArgumentException("cost must be >= 0");
        }
        this.cost = cost;
        this.unlockedItems = List.copyOf(unlockedItems);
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

    public int cost() {
        return cost;
    }

    public List<SlimefunItemId> unlockedItems() {
        return unlockedItems;
    }

    public static final class Builder {
        private final SlimefunItemId id;
        private String displayName;
        private int cost = 0;
        private final List<SlimefunItemId> unlockedItems = new ArrayList<>();

        private Builder(SlimefunItemId id) {
            this.id = Objects.requireNonNull(id, "id");
            this.displayName = id.path();
        }

        public Builder displayName(String displayName) {
            this.displayName = Objects.requireNonNull(displayName, "displayName");
            return this;
        }

        public Builder cost(int cost) {
            if (cost < 0) {
                throw new IllegalArgumentException("cost must be >= 0");
            }
            this.cost = cost;
            return this;
        }

        public Builder unlock(SlimefunItemId itemId) {
            unlockedItems.add(Objects.requireNonNull(itemId, "itemId"));
            return this;
        }

        public Builder unlock(SlimefunItemId... itemIds) {
            Objects.requireNonNull(itemIds, "itemIds");
            for (SlimefunItemId itemId : itemIds) {
                unlock(itemId);
            }
            return this;
        }

        public Research build() {
            return new Research(id, displayName, cost, unlockedItems);
        }
    }
}
