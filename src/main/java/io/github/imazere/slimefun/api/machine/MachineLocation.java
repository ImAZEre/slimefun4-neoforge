package io.github.imazere.slimefun.api.machine;

import java.util.ArrayList;
import java.util.List;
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

    /**
     * Returns a location offset by {@code (dx, dy, dz)} when this key has a parseable dimension and
     * block coordinates; empty otherwise (opaque keys like {@code "here"}).
     */
    public Optional<MachineLocation> offset(int dx, int dy, int dz) {
        Optional<String> dim = dimension();
        OptionalInt ox = x();
        OptionalInt oy = y();
        OptionalInt oz = z();
        if (dim.isEmpty() || ox.isEmpty() || oy.isEmpty() || oz.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(of(dim.get(), ox.getAsInt() + dx, oy.getAsInt() + dy, oz.getAsInt() + dz));
    }

    /** Six cardinal neighbours when coordinates are parseable; empty list otherwise. */
    public List<MachineLocation> cardinalNeighbors() {
        Optional<String> dim = dimension();
        OptionalInt ox = x();
        OptionalInt oy = y();
        OptionalInt oz = z();
        if (dim.isEmpty() || ox.isEmpty() || oy.isEmpty() || oz.isEmpty()) {
            return List.of();
        }
        int x = ox.getAsInt();
        int y = oy.getAsInt();
        int z = oz.getAsInt();
        String d = dim.get();
        List<MachineLocation> neighbors = new ArrayList<>(6);
        neighbors.add(of(d, x + 1, y, z));
        neighbors.add(of(d, x - 1, y, z));
        neighbors.add(of(d, x, y + 1, z));
        neighbors.add(of(d, x, y - 1, z));
        neighbors.add(of(d, x, y, z + 1));
        neighbors.add(of(d, x, y, z - 1));
        return List.copyOf(neighbors);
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
