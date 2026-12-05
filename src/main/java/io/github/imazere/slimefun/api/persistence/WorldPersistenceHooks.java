package io.github.imazere.slimefun.api.persistence;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Versioned world persistence hooks (BlockEntity / SavedData style).
 *
 * <p>Keys are opaque location strings (e.g. {@code barrel:overworld@1,64,-3} or {@code warp:home}).
 * Bridged into Minecraft {@code SavedData} by {@code bridge.persistence}.
 */
public final class WorldPersistenceHooks {
    private final Map<String, PersistedPayload> storage = new ConcurrentHashMap<>();
    private volatile Runnable changeListener;

    /**
     * Saves a payload under {@code key}. Rejects incompatible versions.
     */
    public void save(String key, PersistedPayload payload) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(payload, "payload");
        if (!PersistenceVersion.isCompatible(payload.version())) {
            throw new IllegalArgumentException(
                    "Unsupported persistence version " + payload.version()
                            + " (supported " + PersistenceVersion.MIN_SUPPORTED
                            + ".." + PersistenceVersion.CURRENT + ")");
        }
        storage.put(key, payload);
        notifyChanged();
    }

    public Optional<PersistedPayload> load(String key) {
        Objects.requireNonNull(key, "key");
        PersistedPayload payload = storage.get(key);
        if (payload == null) {
            return Optional.empty();
        }
        if (!PersistenceVersion.isCompatible(payload.version())) {
            return Optional.empty();
        }
        return Optional.of(payload);
    }

    public boolean remove(String key) {
        boolean removed = storage.remove(Objects.requireNonNull(key, "key")) != null;
        if (removed) {
            notifyChanged();
        }
        return removed;
    }

    public int size() {
        return storage.size();
    }

    public void clear() {
        storage.clear();
        notifyChanged();
    }

    public void setChangeListener(Runnable listener) {
        this.changeListener = listener;
    }

    public void clearChangeListener() {
        this.changeListener = null;
    }

    public Map<String, PersistedPayload> snapshot() {
        Map<String, PersistedPayload> out = new LinkedHashMap<>(storage);
        return Collections.unmodifiableMap(out);
    }

    public void loadSnapshot(Map<String, PersistedPayload> snapshot) {
        Objects.requireNonNull(snapshot, "snapshot");
        Runnable previous = changeListener;
        changeListener = null;
        try {
            storage.clear();
            for (Map.Entry<String, PersistedPayload> entry : snapshot.entrySet()) {
                PersistedPayload payload = entry.getValue();
                if (PersistenceVersion.isCompatible(payload.version())) {
                    storage.put(entry.getKey(), payload);
                }
            }
        } finally {
            changeListener = previous;
        }
    }

    private void notifyChanged() {
        Runnable listener = changeListener;
        if (listener != null) {
            listener.run();
        }
    }
}
