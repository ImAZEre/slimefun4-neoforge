package io.github.imazere.slimefun.api.inventory;

import java.util.Objects;
import java.util.Optional;

import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Loader-agnostic stack descriptor for menus and recipe matching.
 *
 * <p>May reference a Slimefun id, a vanilla item id ({@code namespace:path}), or both.
 */
public final class LogicalItemStack {
    public static final LogicalItemStack EMPTY = new LogicalItemStack(null, null, 0);

    private final SlimefunItemId slimefunId;
    private final String vanillaItemId;
    private final int count;

    private LogicalItemStack(SlimefunItemId slimefunId, String vanillaItemId, int count) {
        this.slimefunId = slimefunId;
        this.vanillaItemId = vanillaItemId;
        this.count = count;
        if (count < 0) {
            throw new IllegalArgumentException("count must be >= 0");
        }
        if (count == 0 && (slimefunId != null || vanillaItemId != null)) {
            throw new IllegalArgumentException("non-empty identity requires count > 0");
        }
        if (count > 0 && slimefunId == null && vanillaItemId == null) {
            throw new IllegalArgumentException("count > 0 requires a slimefun or vanilla id");
        }
    }

    public static LogicalItemStack ofSlimefun(SlimefunItemId id, int count) {
        Objects.requireNonNull(id, "id");
        if (count <= 0) {
            return EMPTY;
        }
        return new LogicalItemStack(id, null, count);
    }

    public static LogicalItemStack ofVanilla(String itemId, int count) {
        Objects.requireNonNull(itemId, "itemId");
        String trimmed = itemId.trim();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException("itemId must not be blank");
        }
        if (count <= 0) {
            return EMPTY;
        }
        return new LogicalItemStack(null, trimmed, count);
    }

    public static LogicalItemStack of(SlimefunItemId slimefunId, String vanillaItemId, int count) {
        if (count <= 0) {
            return EMPTY;
        }
        if (slimefunId == null && (vanillaItemId == null || vanillaItemId.isBlank())) {
            throw new IllegalArgumentException("need slimefunId and/or vanillaItemId");
        }
        return new LogicalItemStack(
                slimefunId, vanillaItemId == null ? null : vanillaItemId.trim(), count);
    }

    public boolean isEmpty() {
        return count == 0;
    }

    public Optional<SlimefunItemId> slimefunId() {
        return Optional.ofNullable(slimefunId);
    }

    public Optional<String> vanillaItemId() {
        return Optional.ofNullable(vanillaItemId);
    }

    public int count() {
        return count;
    }

    public LogicalItemStack withCount(int newCount) {
        if (newCount <= 0) {
            return EMPTY;
        }
        if (isEmpty()) {
            throw new IllegalStateException("cannot set count on EMPTY");
        }
        return new LogicalItemStack(slimefunId, vanillaItemId, newCount);
    }

    /**
     * True when both stacks name the same logical item (ignores count). Empty matches empty.
     */
    public boolean sameItem(LogicalItemStack other) {
        Objects.requireNonNull(other, "other");
        if (isEmpty() && other.isEmpty()) {
            return true;
        }
        if (isEmpty() || other.isEmpty()) {
            return false;
        }
        if (slimefunId != null && slimefunId.equals(other.slimefunId)) {
            return true;
        }
        return vanillaItemId != null && vanillaItemId.equals(other.vanillaItemId);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof LogicalItemStack other)) {
            return false;
        }
        return count == other.count
                && Objects.equals(slimefunId, other.slimefunId)
                && Objects.equals(vanillaItemId, other.vanillaItemId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(slimefunId, vanillaItemId, count);
    }

    @Override
    public String toString() {
        if (isEmpty()) {
            return "LogicalItemStack[EMPTY]";
        }
        String id = slimefunId != null ? slimefunId.toString() : vanillaItemId;
        return "LogicalItemStack[" + id + " x" + count + "]";
    }
}
