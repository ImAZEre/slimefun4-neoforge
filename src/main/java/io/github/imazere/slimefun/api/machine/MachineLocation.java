package io.github.imazere.slimefun.api.machine;

import java.util.Objects;

/**
 * Opaque world location key for a placed machine ({@code dimension@x,y,z}).
 */
public final class MachineLocation {
    private final String key;

    private MachineLocation(String key) {
        this.key = Objects.requireNonNull(key, "key");
        if (key.isBlank()) {
            throw new IllegalArgumentException("location key must not be blank");
        }
    }

    public static MachineLocation of(String key) {
        return new MachineLocation(key);
    }

    public static MachineLocation of(String dimension, int x, int y, int z) {
        Objects.requireNonNull(dimension, "dimension");
        if (dimension.isBlank()) {
            throw new IllegalArgumentException("dimension must not be blank");
        }
        return new MachineLocation(dimension + '@' + x + ',' + y + ',' + z);
    }

    public String key() {
        return key;
    }

    @Override
    public String toString() {
        return key;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof MachineLocation other)) {
            return false;
        }
        return key.equals(other.key);
    }

    @Override
    public int hashCode() {
        return key.hashCode();
    }
}
