package io.github.imazere.slimefun.api.network;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import io.github.imazere.slimefun.api.inventory.LogicalItemStack;

/**
 * Shared item storage pool (MSS / AE-style) with filtered insert/extract.
 *
 * <p>Capacity is a total item count across all stored stacks. Same-item stacks merge.
 */
public final class StorageNetwork {
    private final UUID id;
    private final long capacity;
    private final Map<String, LogicalItemStack> slots = new LinkedHashMap<>();
    private long stored;

    public StorageNetwork(UUID id, long capacity) {
        this.id = Objects.requireNonNull(id, "id");
        if (capacity < 0) {
            throw new IllegalArgumentException("capacity must be >= 0");
        }
        this.capacity = capacity;
    }

    public static StorageNetwork create(long capacity) {
        return new StorageNetwork(UUID.randomUUID(), capacity);
    }

    public UUID id() {
        return id;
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

    public synchronized List<LogicalItemStack> contents() {
        return List.copyOf(slots.values());
    }

    public synchronized Optional<LogicalItemStack> find(LogicalItemStack probe) {
        Objects.requireNonNull(probe, "probe");
        if (probe.isEmpty()) {
            return Optional.empty();
        }
        LogicalItemStack found = slots.get(key(probe));
        return Optional.ofNullable(found);
    }

    /**
     * Inserts as many items as fit. Returns the amount actually inserted.
     */
    public synchronized int insert(LogicalItemStack stack) {
        Objects.requireNonNull(stack, "stack");
        if (stack.isEmpty()) {
            return 0;
        }
        int accepted = (int) Math.min(stack.count(), freeCapacity());
        if (accepted <= 0) {
            return 0;
        }
        String k = key(stack);
        LogicalItemStack existing = slots.get(k);
        if (existing == null) {
            slots.put(k, stack.withCount(accepted));
        } else {
            slots.put(k, existing.withCount(existing.count() + accepted));
        }
        stored += accepted;
        return accepted;
    }

    /**
     * Extracts up to {@code amount} of items matching {@code probe} (identity only).
     */
    public synchronized LogicalItemStack extract(LogicalItemStack probe, int amount) {
        Objects.requireNonNull(probe, "probe");
        if (probe.isEmpty() || amount <= 0) {
            return LogicalItemStack.EMPTY;
        }
        String k = key(probe);
        LogicalItemStack existing = slots.get(k);
        if (existing == null || existing.isEmpty()) {
            return LogicalItemStack.EMPTY;
        }
        int taken = Math.min(amount, existing.count());
        if (taken == existing.count()) {
            slots.remove(k);
        } else {
            slots.put(k, existing.withCount(existing.count() - taken));
        }
        stored -= taken;
        return existing.withCount(taken);
    }

    public synchronized int typeCount() {
        return slots.size();
    }

    private static String key(LogicalItemStack stack) {
        if (stack.slimefunId().isPresent()) {
            return "sf:" + stack.slimefunId().get();
        }
        return "van:" + stack.vanillaItemId().orElseThrow();
    }
}
