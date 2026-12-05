package io.github.imazere.slimefun.api.guide;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Per-player research unlock state and XP-cost unlock attempts.
 */
public final class PlayerResearchProgress {
    private final UUID playerId;
    private final Set<SlimefunItemId> unlocked = new LinkedHashSet<>();

    public PlayerResearchProgress(UUID playerId) {
        this.playerId = Objects.requireNonNull(playerId, "playerId");
    }

    public UUID playerId() {
        return playerId;
    }

    public boolean isUnlocked(SlimefunItemId researchId) {
        return unlocked.contains(Objects.requireNonNull(researchId, "researchId"));
    }

    public Set<SlimefunItemId> unlockedResearches() {
        return Collections.unmodifiableSet(unlocked);
    }

    /**
     * Marks a research unlocked without XP checks (commands / persistence restore).
     */
    public boolean grant(SlimefunItemId researchId) {
        return unlocked.add(Objects.requireNonNull(researchId, "researchId"));
    }

    public boolean revoke(SlimefunItemId researchId) {
        return unlocked.remove(Objects.requireNonNull(researchId, "researchId"));
    }

    /**
     * Attempts to unlock {@code research} spending {@code availableXpLevels}.
     *
     * @return levels spent (0 if already unlocked or insufficient XP)
     */
    public int tryUnlock(Research research, int availableXpLevels) {
        Objects.requireNonNull(research, "research");
        if (availableXpLevels < 0) {
            throw new IllegalArgumentException("availableXpLevels must be >= 0");
        }
        if (isUnlocked(research.id())) {
            return 0;
        }
        if (availableXpLevels < research.cost()) {
            return 0;
        }
        unlocked.add(research.id());
        return research.cost();
    }

    /**
     * True when every research that unlocks {@code itemId} is owned (or none exist).
     */
    public boolean canAccessItem(ResearchRegistry researches, SlimefunItemId itemId) {
        Objects.requireNonNull(researches, "researches");
        Objects.requireNonNull(itemId, "itemId");
        return researches.byUnlockedItem(itemId).map(r -> isUnlocked(r.id())).orElse(true);
    }
}
