package io.github.imazere.slimefun.api.item;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Registry of {@link SlimefunItem} definitions keyed by {@link SlimefunItemId}.
 *
 * <p>Thread-safety: intended for registration during mod init (single-threaded), then read-only
 * lookups from game threads. Concurrent mutation after freeze is rejected.
 */
public final class ItemRegistry {
    private final Map<SlimefunItemId, SlimefunItem> items = new LinkedHashMap<>();
    private boolean frozen;

    public synchronized SlimefunItem register(SlimefunItem item) {
        Objects.requireNonNull(item, "item");
        ensureMutable();
        SlimefunItemId id = item.getId();
        if (items.containsKey(id)) {
            throw new IllegalStateException("Item already registered: " + id);
        }
        items.put(id, item);
        item.onRegister();
        return item;
    }

    public synchronized Optional<SlimefunItem> get(SlimefunItemId id) {
        Objects.requireNonNull(id, "id");
        return Optional.ofNullable(items.get(id));
    }

    public synchronized Optional<SlimefunItem> get(String rawId) {
        return get(SlimefunItemId.parse(rawId));
    }

    public synchronized boolean contains(SlimefunItemId id) {
        return items.containsKey(Objects.requireNonNull(id, "id"));
    }

    public synchronized Collection<SlimefunItem> all() {
        return Collections.unmodifiableCollection(items.values());
    }

    public synchronized int size() {
        return items.size();
    }

    /**
     * Freezes the registry so further registrations fail. Call after addon registration completes.
     */
    public synchronized void freeze() {
        frozen = true;
    }

    public synchronized boolean isFrozen() {
        return frozen;
    }

    private void ensureMutable() {
        if (frozen) {
            throw new IllegalStateException("ItemRegistry is frozen; cannot register more items");
        }
    }
}
