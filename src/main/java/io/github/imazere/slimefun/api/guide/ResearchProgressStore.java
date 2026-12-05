package io.github.imazere.slimefun.api.guide;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * In-memory store of {@link PlayerResearchProgress}, keyed by player UUID.
 *
 * <p>Supports snapshot export/import for world {@code SavedData} persistence.
 */
public final class ResearchProgressStore {
    private final Map<UUID, PlayerResearchProgress> byPlayer = new ConcurrentHashMap<>();
    private volatile Runnable changeListener;

    public PlayerResearchProgress of(UUID playerId) {
        Objects.requireNonNull(playerId, "playerId");
        return byPlayer.computeIfAbsent(playerId, id -> new PlayerResearchProgress(id, this::notifyChanged));
    }

    public boolean has(UUID playerId) {
        return byPlayer.containsKey(Objects.requireNonNull(playerId, "playerId"));
    }

    public int playerCount() {
        return byPlayer.size();
    }

    public void clear() {
        byPlayer.clear();
        notifyChanged();
    }

    /**
     * Registers a listener invoked whenever unlock state changes. Replaces any previous listener.
     */
    public void setChangeListener(Runnable listener) {
        this.changeListener = listener;
    }

    public void clearChangeListener() {
        this.changeListener = null;
    }

    /**
     * Full snapshot for persistence: player UUID → unlocked research ids.
     */
    public Map<UUID, Set<SlimefunItemId>> snapshot() {
        Map<UUID, Set<SlimefunItemId>> out = new LinkedHashMap<>();
        for (Map.Entry<UUID, PlayerResearchProgress> entry : byPlayer.entrySet()) {
            Set<SlimefunItemId> unlocked = entry.getValue().unlockedResearches();
            if (!unlocked.isEmpty()) {
                out.put(entry.getKey(), Set.copyOf(unlocked));
            }
        }
        return Collections.unmodifiableMap(out);
    }

    /**
     * Replaces all progress from a persistence snapshot. Does not fire the change listener (load
     * path).
     */
    public void loadSnapshot(Map<UUID, Set<SlimefunItemId>> snapshot) {
        Objects.requireNonNull(snapshot, "snapshot");
        Runnable previous = changeListener;
        changeListener = null;
        try {
            byPlayer.clear();
            for (Map.Entry<UUID, Set<SlimefunItemId>> entry : snapshot.entrySet()) {
                PlayerResearchProgress progress =
                        new PlayerResearchProgress(entry.getKey(), this::notifyChanged);
                for (SlimefunItemId researchId : entry.getValue()) {
                    progress.grant(researchId);
                }
                byPlayer.put(entry.getKey(), progress);
            }
        } finally {
            changeListener = previous;
        }
    }

    void notifyChanged() {
        Runnable listener = changeListener;
        if (listener != null) {
            listener.run();
        }
    }
}
