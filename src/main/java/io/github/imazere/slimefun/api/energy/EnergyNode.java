package io.github.imazere.slimefun.api.energy;

import java.util.Objects;
import java.util.UUID;

/**
 * A node in an energy network graph (generator, capacitor, consumer, or connector).
 *
 * <p>Capacity and stored energy are in abstract "SF energy" units — not Forge Energy / FE yet.
 */
public final class EnergyNode {
    private final UUID id;
    private final EnergyNodeType type;
    private final long capacity;
    private long stored;

    public EnergyNode(UUID id, EnergyNodeType type, long capacity) {
        this.id = Objects.requireNonNull(id, "id");
        this.type = Objects.requireNonNull(type, "type");
        if (capacity < 0) {
            throw new IllegalArgumentException("capacity must be >= 0");
        }
        this.capacity = capacity;
        this.stored = 0;
    }

    public static EnergyNode create(EnergyNodeType type, long capacity) {
        return new EnergyNode(UUID.randomUUID(), type, capacity);
    }

    public UUID id() {
        return id;
    }

    public EnergyNodeType type() {
        return type;
    }

    public long capacity() {
        return capacity;
    }

    public long stored() {
        return stored;
    }

    public long freeCapacity() {
        return capacity - stored;
    }

    /**
     * Overwrites stored energy. Used by persistence and FE bridge transaction rollbacks.
     *
     * @throws IllegalArgumentException if {@code amount} is negative or exceeds capacity
     */
    public void setStored(long amount) {
        if (amount < 0 || amount > capacity) {
            throw new IllegalArgumentException(
                    "stored must be between 0 and capacity (" + capacity + "), got " + amount);
        }
        this.stored = amount;
    }

    /**
     * Inserts up to {@code amount} energy. Returns the amount actually inserted.
     */
    public long insert(long amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("amount must be >= 0");
        }
        long accepted = Math.min(amount, freeCapacity());
        stored += accepted;
        return accepted;
    }

    /**
     * Extracts up to {@code amount} energy. Returns the amount actually extracted.
     */
    public long extract(long amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("amount must be >= 0");
        }
        long taken = Math.min(amount, stored);
        stored -= taken;
        return taken;
    }
}
