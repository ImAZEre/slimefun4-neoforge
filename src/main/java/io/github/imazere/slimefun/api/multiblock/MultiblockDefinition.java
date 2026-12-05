package io.github.imazere.slimefun.api.multiblock;

import java.util.Objects;

import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Registered multiblock: pattern + interaction handler, keyed by trigger item id.
 */
public final class MultiblockDefinition {
    private final SlimefunItemId id;
    private final String displayName;
    private final MultiblockPattern pattern;
    private final MultiblockHandler handler;

    private MultiblockDefinition(
            SlimefunItemId id, String displayName, MultiblockPattern pattern, MultiblockHandler handler) {
        this.id = id;
        this.displayName = displayName;
        this.pattern = pattern;
        this.handler = handler;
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

    public MultiblockPattern pattern() {
        return pattern;
    }

    public MultiblockHandler handler() {
        return handler;
    }

    public static final class Builder {
        private final SlimefunItemId id;
        private String displayName;
        private MultiblockPattern pattern;
        private MultiblockHandler handler = interaction -> false;

        private Builder(SlimefunItemId id) {
            this.id = Objects.requireNonNull(id, "id");
            this.displayName = id.path();
        }

        public Builder displayName(String displayName) {
            this.displayName = Objects.requireNonNull(displayName, "displayName");
            if (displayName.isBlank()) {
                throw new IllegalArgumentException("displayName must not be blank");
            }
            return this;
        }

        public Builder pattern(MultiblockPattern pattern) {
            this.pattern = Objects.requireNonNull(pattern, "pattern");
            return this;
        }

        public Builder handler(MultiblockHandler handler) {
            this.handler = Objects.requireNonNull(handler, "handler");
            return this;
        }

        public MultiblockDefinition build() {
            if (pattern == null) {
                throw new IllegalStateException("pattern is required for " + id);
            }
            return new MultiblockDefinition(id, displayName, pattern, handler);
        }
    }
}
