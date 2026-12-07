package io.github.imazere.slimefun.bridge.guide;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks players who clicked Search and should have the next chat message treated as a query.
 */
public final class GuideSearchPrompt {
    private static final Map<UUID, Long> PENDING = new ConcurrentHashMap<>();
    private static final long TTL_MS = 60_000L;

    private GuideSearchPrompt() {}

    public static void await(UUID playerId) {
        PENDING.put(Objects.requireNonNull(playerId, "playerId"), System.currentTimeMillis());
    }

    public static boolean takeIfPending(UUID playerId) {
        Long started = PENDING.remove(Objects.requireNonNull(playerId, "playerId"));
        if (started == null) {
            return false;
        }
        return System.currentTimeMillis() - started <= TTL_MS;
    }

    public static void clear(UUID playerId) {
        PENDING.remove(playerId);
    }
}
