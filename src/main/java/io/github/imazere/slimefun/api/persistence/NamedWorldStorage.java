package io.github.imazere.slimefun.api.persistence;

import java.util.Objects;
import java.util.Optional;

/**
 * Convenience keys for barrel / warp-style persistence on top of {@link WorldPersistenceHooks}.
 */
public final class NamedWorldStorage {
    public static final String BARREL_PREFIX = "barrel:";
    public static final String WARP_PREFIX = "warp:";

    private final WorldPersistenceHooks hooks;

    public NamedWorldStorage(WorldPersistenceHooks hooks) {
        this.hooks = Objects.requireNonNull(hooks, "hooks");
    }

    public void saveBarrel(String locationKey, String contents) {
        hooks.save(BARREL_PREFIX + requireKey(locationKey), PersistedPayload.ofCurrent(contents));
    }

    public Optional<String> loadBarrel(String locationKey) {
        return hooks.load(BARREL_PREFIX + requireKey(locationKey)).map(PersistedPayload::data);
    }

    public boolean removeBarrel(String locationKey) {
        return hooks.remove(BARREL_PREFIX + requireKey(locationKey));
    }

    public void saveWarp(String name, String destination) {
        hooks.save(WARP_PREFIX + requireKey(name), PersistedPayload.ofCurrent(destination));
    }

    public Optional<String> loadWarp(String name) {
        return hooks.load(WARP_PREFIX + requireKey(name)).map(PersistedPayload::data);
    }

    public boolean removeWarp(String name) {
        return hooks.remove(WARP_PREFIX + requireKey(name));
    }

    private static String requireKey(String key) {
        Objects.requireNonNull(key, "key");
        if (key.isBlank()) {
            throw new IllegalArgumentException("key must not be blank");
        }
        return key.trim();
    }
}
