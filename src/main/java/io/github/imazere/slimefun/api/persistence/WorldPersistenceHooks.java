package io.github.imazere.slimefun.api.persistence;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Versioned world persistence hooks (BlockEntity / SavedData style stub).
 *
 * <p>Keys are opaque location strings (e.g. {@code overworld@1,64,-3} or a SavedData name).
 * This does not yet wire into Minecraft {@code BlockEntity} or {@code SavedData}; it defines
 * the save/load contract addons and core machines will share.
 */
public final class WorldPersistenceHooks {
    private final Map<String, PersistedPayload> storage = new ConcurrentHashMap<>();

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
        return storage.remove(Objects.requireNonNull(key, "key")) != null;
    }

    public int size() {
        return storage.size();
    }

    public void clear() {
        storage.clear();
    }
}
