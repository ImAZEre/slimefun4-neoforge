package io.github.imazere.slimefun.api.gps;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * In-memory GPS waypoints keyed by owner player id. Persisted via {@link #encode}/{@link #decode}
 * blobs for {@code NamedWorldStorage} warps.
 */
public final class GpsWaypointStore {
    public record Waypoint(String name, String dimension, int x, int y, int z) {
        public Waypoint {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(dimension, "dimension");
        }

        public String encode() {
            return name + "|" + dimension + "|" + x + "|" + y + "|" + z;
        }

        public static Optional<Waypoint> decode(String raw) {
            if (raw == null || raw.isBlank()) {
                return Optional.empty();
            }
            String[] parts = raw.split("\\|", 5);
            if (parts.length != 5) {
                return Optional.empty();
            }
            try {
                return Optional.of(new Waypoint(
                        parts[0],
                        parts[1],
                        Integer.parseInt(parts[2]),
                        Integer.parseInt(parts[3]),
                        Integer.parseInt(parts[4])));
            } catch (NumberFormatException ex) {
                return Optional.empty();
            }
        }
    }

    private final Map<UUID, LinkedHashMap<String, Waypoint>> byOwner = new LinkedHashMap<>();

    public synchronized void put(UUID owner, Waypoint waypoint) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(waypoint, "waypoint");
        byOwner.computeIfAbsent(owner, id -> new LinkedHashMap<>()).put(waypoint.name(), waypoint);
    }

    public synchronized Optional<Waypoint> get(UUID owner, String name) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(name, "name");
        LinkedHashMap<String, Waypoint> map = byOwner.get(owner);
        if (map == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(map.get(name));
    }

    public synchronized Optional<Waypoint> first(UUID owner) {
        Objects.requireNonNull(owner, "owner");
        LinkedHashMap<String, Waypoint> map = byOwner.get(owner);
        if (map == null || map.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(map.values().iterator().next());
    }

    public synchronized List<Waypoint> list(UUID owner) {
        Objects.requireNonNull(owner, "owner");
        LinkedHashMap<String, Waypoint> map = byOwner.get(owner);
        if (map == null) {
            return List.of();
        }
        return Collections.unmodifiableList(new ArrayList<>(map.values()));
    }

    public synchronized String encodeOwner(UUID owner) {
        List<Waypoint> points = list(owner);
        StringBuilder sb = new StringBuilder();
        for (Waypoint point : points) {
            if (!sb.isEmpty()) {
                sb.append(';');
            }
            sb.append(point.encode());
        }
        return sb.toString();
    }

    public synchronized void decodeOwner(UUID owner, String blob) {
        Objects.requireNonNull(owner, "owner");
        if (blob == null || blob.isBlank()) {
            return;
        }
        for (String part : blob.split(";")) {
            Waypoint.decode(part).ifPresent(wp -> put(owner, wp));
        }
    }
}
