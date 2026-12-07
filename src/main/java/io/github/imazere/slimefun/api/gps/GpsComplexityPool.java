package io.github.imazere.slimefun.api.gps;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Per-owner GPS network complexity contributed by transmitters and spent on teleports.
 */
public final class GpsComplexityPool {
    private final Map<UUID, Long> complexity = new LinkedHashMap<>();

    public synchronized long get(UUID owner) {
        Objects.requireNonNull(owner, "owner");
        return complexity.getOrDefault(owner, 0L);
    }

    public synchronized void add(UUID owner, long amount) {
        Objects.requireNonNull(owner, "owner");
        if (amount <= 0) {
            return;
        }
        complexity.merge(owner, amount, Long::sum);
    }

    /**
     * @return {@code true} when {@code cost} was fully deducted
     */
    public synchronized boolean consume(UUID owner, long cost) {
        Objects.requireNonNull(owner, "owner");
        if (cost <= 0) {
            return true;
        }
        long current = complexity.getOrDefault(owner, 0L);
        if (current < cost) {
            return false;
        }
        complexity.put(owner, current - cost);
        return true;
    }

    /** Transmitter tier → complexity per successful powered tick (upstream-ish scale). */
    public static long contributionForTransmitter(String transmitterPath) {
        return switch (transmitterPath) {
            case "gps_transmitter" -> 1L;
            case "gps_transmitter_2" -> 4L;
            case "gps_transmitter_3" -> 16L;
            case "gps_transmitter_4" -> 64L;
            default -> 0L;
        };
    }

    public static long teleportCost(GpsWaypointStore.Waypoint waypoint, int fromX, int fromY, int fromZ) {
        long dx = Math.abs(waypoint.x() - fromX);
        long dy = Math.abs(waypoint.y() - fromY);
        long dz = Math.abs(waypoint.z() - fromZ);
        long dist = dx + dy + dz;
        return Math.max(10L, dist / 4L);
    }
}
