package io.github.imazere.slimefun.api.guide;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory store of {@link PlayerResearchProgress}, keyed by player UUID.
 */
public final class ResearchProgressStore {
    private final Map<UUID, PlayerResearchProgress> byPlayer = new ConcurrentHashMap<>();

    public PlayerResearchProgress of(UUID playerId) {
        Objects.requireNonNull(playerId, "playerId");
        return byPlayer.computeIfAbsent(playerId, PlayerResearchProgress::new);
    }

    public boolean has(UUID playerId) {
        return byPlayer.containsKey(Objects.requireNonNull(playerId, "playerId"));
    }

    public int playerCount() {
        return byPlayer.size();
    }

    public void clear() {
        byPlayer.clear();
    }
}
