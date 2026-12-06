package io.github.imazere.slimefun.api.item;

/**
 * Rechargeable item energy (upstream {@code Rechargeable} / jetpack charge units).
 *
 * <p>Charge is stored in abstract joules matching Slimefun4 item lore capacities.
 */
public final class ItemCharge {
    private final float capacity;
    private float stored;

    public ItemCharge(float capacity) {
        this(capacity, 0f);
    }

    public ItemCharge(float capacity, float stored) {
        if (capacity < 0f) {
            throw new IllegalArgumentException("capacity must be >= 0");
        }
        if (stored < 0f || stored > capacity) {
            throw new IllegalArgumentException(
                    "stored must be between 0 and capacity (" + capacity + "), got " + stored);
        }
        this.capacity = capacity;
        this.stored = stored;
    }

    public float capacity() {
        return capacity;
    }

    public float stored() {
        return stored;
    }

    public float freeCapacity() {
        return capacity - stored;
    }

    public void setStored(float amount) {
        if (amount < 0f || amount > capacity) {
            throw new IllegalArgumentException(
                    "stored must be between 0 and capacity (" + capacity + "), got " + amount);
        }
        this.stored = amount;
    }

    /** Inserts up to {@code amount}; returns the amount actually inserted. */
    public float insert(float amount) {
        if (amount < 0f) {
            throw new IllegalArgumentException("amount must be >= 0");
        }
        float accepted = Math.min(amount, freeCapacity());
        stored += accepted;
        return accepted;
    }

    /**
     * Removes {@code amount} if available.
     *
     * @return {@code true} when the full amount was deducted
     */
    public boolean remove(float amount) {
        if (amount < 0f) {
            throw new IllegalArgumentException("amount must be >= 0");
        }
        if (stored + 1.0E-6f < amount) {
            return false;
        }
        stored = Math.max(0f, stored - amount);
        return true;
    }
}
