package io.github.imazere.slimefun.bridge.guide;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.server.level.ServerPlayer;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.guide.GuideBookSession;

/**
 * Keeps the active guide session per player while the chest UI is open.
 */
public final class GuideSessionTracker {
    private static final Map<UUID, GuideBookSession> SESSIONS = new ConcurrentHashMap<>();

    private GuideSessionTracker() {}

    public static GuideBookSession getOrCreate(ServerPlayer player) {
        Objects.requireNonNull(player, "player");
        return SESSIONS.computeIfAbsent(
                player.getUUID(), id -> Slimefun.api().guide().openBook(id));
    }

    public static void put(ServerPlayer player, GuideBookSession session) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(session, "session");
        SESSIONS.put(player.getUUID(), session);
    }

    public static void clear(UUID playerId) {
        SESSIONS.remove(Objects.requireNonNull(playerId, "playerId"));
    }
}
