package io.github.imazere.slimefun.api.machine;

import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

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

    public Optional<String> dimension() {
        int at = key.indexOf('@');
        if (at <= 0) {
            return Optional.empty();
        }
        return Optional.of(key.substring(0, at));
    }

    public OptionalInt x() {
        return coord(0);
    }

    public OptionalInt y() {
        return coord(1);
    }

    public OptionalInt z() {
        return coord(2);
    }

    private OptionalInt coord(int index) {
        int at = key.indexOf('@');
        if (at < 0) {
            return OptionalInt.empty();
        }
        String[] parts = key.substring(at + 1).split(",");
        if (index >= parts.length) {
            return OptionalInt.empty();
        }
        try {
            return OptionalInt.of(Integer.parseInt(parts[index].trim()));
        } catch (NumberFormatException ex) {
            return OptionalInt.empty();
        }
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
