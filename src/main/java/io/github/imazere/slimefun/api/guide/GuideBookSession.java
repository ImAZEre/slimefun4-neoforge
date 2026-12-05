package io.github.imazere.slimefun.api.guide;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Per-player guide navigation state (home / groups / researches / item detail).
 *
 * <p>Chest GUI rendering is deferred to a bridge; this models unlock-aware browsing.
 */
public final class GuideBookSession {
    private final UUID playerId;
    private final GuideIndex guide;
    private final ResearchProgressStore progress;
    private GuidePageType pageType = GuidePageType.HOME;
    private SlimefunItemId focusId;
    private final List<GuidePageType> history = new ArrayList<>();

    public GuideBookSession(UUID playerId, GuideIndex guide, ResearchProgressStore progress) {
        this.playerId = Objects.requireNonNull(playerId, "playerId");
        this.guide = Objects.requireNonNull(guide, "guide");
        this.progress = Objects.requireNonNull(progress, "progress");
    }

    public UUID playerId() {
        return playerId;
    }

    public GuidePageType pageType() {
        return pageType;
    }

    public Optional<SlimefunItemId> focusId() {
        return Optional.ofNullable(focusId);
    }

    public PlayerResearchProgress researchProgress() {
        return progress.of(playerId);
    }

    public void openHome() {
        pushHistory();
        pageType = GuidePageType.HOME;
        focusId = null;
    }

    public void openGroupList() {
        pushHistory();
        pageType = GuidePageType.GROUP_LIST;
        focusId = null;
    }

    public void openGroup(SlimefunItemId groupId) {
        Objects.requireNonNull(groupId, "groupId");
        if (guide.itemGroups().get(groupId).isEmpty()) {
            throw new IllegalArgumentException("Unknown group: " + groupId);
        }
        pushHistory();
        pageType = GuidePageType.GROUP;
        focusId = groupId;
    }

    public void openResearchList() {
        pushHistory();
        pageType = GuidePageType.RESEARCH_LIST;
        focusId = null;
    }

    public void openResearch(SlimefunItemId researchId) {
        Objects.requireNonNull(researchId, "researchId");
        if (guide.researches().get(researchId).isEmpty()) {
            throw new IllegalArgumentException("Unknown research: " + researchId);
        }
        pushHistory();
        pageType = GuidePageType.RESEARCH;
        focusId = researchId;
    }

    public void openItem(SlimefunItemId itemId) {
        Objects.requireNonNull(itemId, "itemId");
        pushHistory();
        pageType = GuidePageType.ITEM;
        focusId = itemId;
    }

    /**
     * Unlocks the focused research when on a research page and XP is sufficient.
     *
     * @return levels spent
     */
    public int unlockFocused(int availableXpLevels) {
        if (pageType != GuidePageType.RESEARCH || focusId == null) {
            return 0;
        }
        Research research = guide.researches().get(focusId).orElseThrow();
        return researchProgress().tryUnlock(research, availableXpLevels);
    }

    public boolean back() {
        if (history.isEmpty()) {
            return false;
        }
        pageType = history.remove(history.size() - 1);
        // Focus is best-effort; callers re-open with an id when needed.
        if (pageType == GuidePageType.HOME
                || pageType == GuidePageType.GROUP_LIST
                || pageType == GuidePageType.RESEARCH_LIST) {
            focusId = null;
        }
        return true;
    }

    public List<ItemGroup> visibleGroups() {
        return guide.itemGroups().all().stream().toList();
    }

    public List<Research> visibleResearches() {
        return guide.researches().all().stream().toList();
    }

    public boolean isResearchUnlocked(SlimefunItemId researchId) {
        return researchProgress().isUnlocked(researchId);
    }

    public boolean canAccessItem(SlimefunItemId itemId) {
        return researchProgress().canAccessItem(guide.researches(), itemId);
    }

    private void pushHistory() {
        history.add(pageType);
    }
}
