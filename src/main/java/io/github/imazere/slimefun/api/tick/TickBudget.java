package io.github.imazere.slimefun.api.tick;

/**
 * Per-server-tick budget for machine work.
 *
 * <p>When the budget is exhausted, remaining machines wait until the next tick (fair round-robin).
 */
public final class TickBudget {
    private final int capacity;
    private int remaining;

    public TickBudget(int capacity) {
        if (capacity < 1) {
            throw new IllegalArgumentException("capacity must be >= 1");
        }
        this.capacity = capacity;
        this.remaining = capacity;
    }

    public int capacity() {
        return capacity;
    }

    public int remaining() {
        return remaining;
    }

    public boolean hasRemaining() {
        return remaining > 0;
    }

    /**
     * Attempts to spend {@code cost} units. Returns {@code true} if the spend was accepted.
     */
    public boolean trySpend(int cost) {
        if (cost < 0) {
            throw new IllegalArgumentException("cost must be >= 0");
        }
        if (cost == 0) {
            return true;
        }
        if (remaining < cost) {
            return false;
        }
        remaining -= cost;
        return true;
    }

    public void reset() {
        remaining = capacity;
    }
}
