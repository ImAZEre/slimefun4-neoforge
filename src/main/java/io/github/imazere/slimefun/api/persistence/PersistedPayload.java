package io.github.imazere.slimefun.api.persistence;

import java.util.Objects;

/**
 * Versioned opaque payload for world persistence hooks.
 *
 * <p>Data is a UTF-8 string blob for the stub layer (later: NBT / Data Components / codec).
 */
public final class PersistedPayload {
    private final int version;
    private final String data;

    public PersistedPayload(int version, String data) {
        if (version < 1) {
            throw new IllegalArgumentException("version must be >= 1");
        }
        this.version = version;
        this.data = Objects.requireNonNull(data, "data");
    }

    public static PersistedPayload ofCurrent(String data) {
        return new PersistedPayload(PersistenceVersion.CURRENT, data);
    }

    public int version() {
        return version;
    }

    public String data() {
        return data;
    }
}
