package io.github.imazere.slimefun.api.inventory;

import java.util.Objects;
import java.util.Optional;
import java.util.OptionalDouble;

import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Loader-agnostic stack descriptor for menus and recipe matching.
 *
 * <p>May reference a Slimefun id, a vanilla item id ({@code namespace:path}), or both. Optional
 * {@linkplain #itemCharge() item charge} mirrors rechargeable ItemStack data components for
 * charging-bench / jetpack bridging.
 */
public final class LogicalItemStack {
    public static final LogicalItemStack EMPTY = new LogicalItemStack(null, null, 0, null, false);

    private final SlimefunItemId slimefunId;
    private final String vanillaItemId;
    private final int count;
    private final Float itemCharge;
    private final boolean weaknessPotion;

    private LogicalItemStack(
            SlimefunItemId slimefunId, String vanillaItemId, int count, Float itemCharge, boolean weaknessPotion) {
        this.slimefunId = slimefunId;
        this.vanillaItemId = vanillaItemId;
        this.count = count;
        this.itemCharge = itemCharge;
        this.weaknessPotion = weaknessPotion;
        if (count < 0) {
            throw new IllegalArgumentException("count must be >= 0");
        }
        if (count == 0 && (slimefunId != null || vanillaItemId != null)) {
            throw new IllegalArgumentException("non-empty identity requires count > 0");
        }
        if (count > 0 && slimefunId == null && vanillaItemId == null) {
            throw new IllegalArgumentException("count > 0 requires a slimefun or vanilla id");
        }
        if (itemCharge != null && itemCharge < 0f) {
            throw new IllegalArgumentException("itemCharge must be >= 0");
        }
    }

    public static LogicalItemStack ofSlimefun(SlimefunItemId id, int count) {
        Objects.requireNonNull(id, "id");
        if (count <= 0) {
            return EMPTY;
        }
        return new LogicalItemStack(id, null, count, null, false);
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
        return new LogicalItemStack(null, trimmed, count, null, false);
    }

    public static LogicalItemStack of(SlimefunItemId slimefunId, String vanillaItemId, int count) {
        if (count <= 0) {
            return EMPTY;
        }
        if (slimefunId == null && (vanillaItemId == null || vanillaItemId.isBlank())) {
            throw new IllegalArgumentException("need slimefunId and/or vanillaItemId");
        }
        return new LogicalItemStack(
                slimefunId, vanillaItemId == null ? null : vanillaItemId.trim(), count, null, false);
    }

    public boolean weaknessPotion() {
        return weaknessPotion;
    }

    public LogicalItemStack withWeaknessPotion() {
        if (isEmpty()) {
            throw new IllegalStateException("cannot set weakness on EMPTY");
        }
        return new LogicalItemStack(slimefunId, vanillaItemId, count, itemCharge, true);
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

    /** Stored rechargeable charge when present (unset for most stacks). */
    public OptionalDouble itemCharge() {
        return itemCharge == null ? OptionalDouble.empty() : OptionalDouble.of(itemCharge);
    }

    public LogicalItemStack withCount(int newCount) {
        if (newCount <= 0) {
            return EMPTY;
        }
        if (isEmpty()) {
            throw new IllegalStateException("cannot set count on EMPTY");
        }
        return new LogicalItemStack(slimefunId, vanillaItemId, newCount, itemCharge, weaknessPotion);
    }

    public LogicalItemStack withCharge(float charge) {
        if (isEmpty()) {
            throw new IllegalStateException("cannot set charge on EMPTY");
        }
        if (charge < 0f) {
            throw new IllegalArgumentException("charge must be >= 0");
        }
        return new LogicalItemStack(slimefunId, vanillaItemId, count, charge, weaknessPotion);
    }

    public LogicalItemStack withoutCharge() {
        if (isEmpty() || itemCharge == null) {
            return this;
        }
        return new LogicalItemStack(slimefunId, vanillaItemId, count, null, weaknessPotion);
    }

    /**
     * True when both stacks name the same logical item (ignores count and charge). Empty matches
     * empty.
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
                && weaknessPotion == other.weaknessPotion
                && Objects.equals(slimefunId, other.slimefunId)
                && Objects.equals(vanillaItemId, other.vanillaItemId)
                && Objects.equals(itemCharge, other.itemCharge);
    }

    @Override
    public int hashCode() {
        return Objects.hash(slimefunId, vanillaItemId, count, itemCharge, weaknessPotion);
    }

    @Override
    public String toString() {
        if (isEmpty()) {
            return "LogicalItemStack[EMPTY]";
        }
        String id = slimefunId != null ? slimefunId.toString() : vanillaItemId;
        if (itemCharge != null) {
            return "LogicalItemStack[" + id + " x" + count + " charge=" + itemCharge + "]";
        }
        return "LogicalItemStack[" + id + " x" + count + "]";
    }
}
