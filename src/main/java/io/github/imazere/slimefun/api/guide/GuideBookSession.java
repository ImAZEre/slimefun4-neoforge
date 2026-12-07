package io.github.imazere.slimefun.api.guide;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import io.github.imazere.slimefun.api.i18n.LanguagePack;
import io.github.imazere.slimefun.api.item.SlimefunItem;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Per-player guide navigation state (upstream Survival/Cheat guide session).
 *
 * <p>Models unlock-aware browsing, search, settings, pagination, and history with focus.
 */
public final class GuideBookSession {
    public static final int PAGE_SIZE = 36;

    private final UUID playerId;
    private final GuideIndex guide;
    private final ResearchProgressStore progress;
    private GuideMode mode = GuideMode.SURVIVAL;
    private GuidePageType pageType = GuidePageType.HOME;
    private SlimefunItemId focusId;
    private String searchTerm;
    private int page = 1;
    private int recipeIndex;
    /** Cycles MaterialChoice / tag alternatives shown on the item recipe page. */
    private int ingredientCycleTick;
    private final List<GuideHistoryEntry> history = new ArrayList<>();
    private boolean learningAnimation = true;
    private boolean fireworks = true;
    /** Active Guide language pack code ({@code en_us}, {@code de_de}, …). */
    private String languageCode = LanguagePack.DEFAULT_CODE;

    public GuideBookSession(UUID playerId, GuideIndex guide, ResearchProgressStore progress) {
        this.playerId = Objects.requireNonNull(playerId, "playerId");
        this.guide = Objects.requireNonNull(guide, "guide");
        this.progress = Objects.requireNonNull(progress, "progress");
    }

    public UUID playerId() {
        return playerId;
    }

    public GuideMode mode() {
        return mode;
    }

    public void setMode(GuideMode mode) {
        this.mode = Objects.requireNonNull(mode, "mode");
    }

    public GuidePageType pageType() {
        return pageType;
    }

    public Optional<SlimefunItemId> focusId() {
        return Optional.ofNullable(focusId);
    }

    public Optional<String> searchTerm() {
        return Optional.ofNullable(searchTerm);
    }

    public int page() {
        return page;
    }

    public int recipeIndex() {
        return recipeIndex;
    }

    public int ingredientCycleTick() {
        return ingredientCycleTick;
    }

    public void bumpIngredientCycle() {
        ingredientCycleTick++;
    }

    public boolean learningAnimation() {
        return learningAnimation;
    }

    public void setLearningAnimation(boolean learningAnimation) {
        this.learningAnimation = learningAnimation;
    }

    public boolean fireworks() {
        return fireworks;
    }

    public void setFireworks(boolean fireworks) {
        this.fireworks = fireworks;
    }

    public String languageCode() {
        return languageCode;
    }

    public void setLanguageCode(String languageCode) {
        this.languageCode = LanguagePack.normalizeCode(
                Objects.requireNonNull(languageCode, "languageCode"));
    }

    public PlayerResearchProgress researchProgress() {
        return progress.of(playerId);
    }

    /** Opens the main menu (paginated root groups). Clears survival history like upstream. */
    public void openHome() {
        openHome(1, true);
    }

    public void openHome(int page, boolean clearHistory) {
        if (clearHistory && mode.isSurvival()) {
            history.clear();
        } else if (!clearHistory) {
            pushHistory();
        }
        this.pageType = GuidePageType.HOME;
        this.focusId = null;
        this.searchTerm = null;
        this.page = Math.max(1, page);
        this.recipeIndex = 0;
    }

    /** @deprecated use {@link #openHome()}; kept for older call sites that meant group list. */
    @Deprecated
    public void openGroupList() {
        openHome(1, false);
    }

    public void openGroup(SlimefunItemId groupId) {
        openGroup(groupId, 1);
    }

    public void openGroup(SlimefunItemId groupId, int page) {
        Objects.requireNonNull(groupId, "groupId");
        Optional<FlexItemGroup> flex = guide.flexGroups().get(groupId);
        if (flex.isPresent()) {
            pushHistory();
            focusId = groupId;
            searchTerm = null;
            this.page = 1;
            recipeIndex = 0;
            // Built-in flex shells map to dedicated pages; custom flex handlers still fire.
            if ("flex_contributors".equals(groupId.path())) {
                pageType = GuidePageType.CONTRIBUTORS;
                return;
            }
            if ("flex_languages".equals(groupId.path())) {
                pageType = GuidePageType.LANGUAGES;
                return;
            }
            pageType = GuidePageType.GROUP;
            flex.get().open(playerId, mode);
            return;
        }
        if (guide.itemGroups().get(groupId).isEmpty()) {
            throw new IllegalArgumentException("Unknown group: " + groupId);
        }
        pushHistory();
        pageType = GuidePageType.GROUP;
        focusId = groupId;
        searchTerm = null;
        this.page = Math.max(1, page);
        recipeIndex = 0;
    }

    public void openContributors() {
        pushHistory();
        pageType = GuidePageType.CONTRIBUTORS;
        focusId = null;
        searchTerm = null;
        page = 1;
        recipeIndex = 0;
    }

    public void openLanguages() {
        pushHistory();
        pageType = GuidePageType.LANGUAGES;
        focusId = null;
        searchTerm = null;
        page = 1;
        recipeIndex = 0;
    }

    public void openResearchList() {
        openResearchList(1);
    }

    public void openResearchList(int page) {
        pushHistory();
        pageType = GuidePageType.RESEARCH_LIST;
        focusId = null;
        searchTerm = null;
        this.page = Math.max(1, page);
        recipeIndex = 0;
    }

    public void openResearch(SlimefunItemId researchId) {
        Objects.requireNonNull(researchId, "researchId");
        if (guide.researches().get(researchId).isEmpty()) {
            throw new IllegalArgumentException("Unknown research: " + researchId);
        }
        pushHistory();
        pageType = GuidePageType.RESEARCH;
        focusId = researchId;
        searchTerm = null;
        page = 1;
        recipeIndex = 0;
    }

    public void openItem(SlimefunItemId itemId) {
        openItem(itemId, 0);
    }

    public void openItem(SlimefunItemId itemId, int recipeIndex) {
        Objects.requireNonNull(itemId, "itemId");
        pushHistory();
        pageType = GuidePageType.ITEM;
        focusId = itemId;
        searchTerm = null;
        page = 1;
        this.recipeIndex = Math.max(0, recipeIndex);
    }

    public void openSearch(String term) {
        openSearch(term, true);
    }

    public void openSearch(String term, boolean addToHistory) {
        Objects.requireNonNull(term, "term");
        String normalized = term.trim();
        if (normalized.isEmpty()) {
            return;
        }
        if (addToHistory) {
            pushHistory();
        }
        pageType = GuidePageType.SEARCH;
        focusId = null;
        searchTerm = normalized;
        page = 1;
        recipeIndex = 0;
    }

    public void openSettings() {
        pushHistory();
        pageType = GuidePageType.SETTINGS;
        focusId = null;
        searchTerm = null;
        page = 1;
        recipeIndex = 0;
    }

    public void setPage(int page) {
        this.page = Math.max(1, page);
    }

    public void setRecipeIndex(int recipeIndex) {
        this.recipeIndex = Math.max(0, recipeIndex);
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

    /**
     * Unlocks the research that gates {@code itemId} (survival locked-tile click).
     *
     * @return levels spent
     */
    public int unlockItem(SlimefunItemId itemId, int availableXpLevels) {
        Objects.requireNonNull(itemId, "itemId");
        Optional<Research> research = guide.researches().byUnlockedItem(itemId);
        if (research.isEmpty()) {
            return 0;
        }
        return researchProgress().tryUnlock(research.get(), availableXpLevels);
    }

    public boolean back() {
        if (history.isEmpty()) {
            return false;
        }
        GuideHistoryEntry entry = history.remove(history.size() - 1);
        applyEntry(entry);
        return true;
    }

    /** Root groups only, tier-ordered; seasonal groups filtered by calendar month. */
    public List<ItemGroup> visibleGroups() {
        int month = LocalDate.now().getMonthValue();
        return guide.itemGroups().roots().stream()
                .filter(g -> isSeasonVisible(g, month))
                .sorted(Comparator.comparingInt(ItemGroup::tier).thenComparing(g -> g.id().toString()))
                .toList();
    }

    public List<ItemGroup> childGroups(SlimefunItemId parentId) {
        int month = LocalDate.now().getMonthValue();
        return guide.itemGroups().childrenOf(parentId).stream()
                .filter(g -> isSeasonVisible(g, month))
                .toList();
    }

    public List<Research> visibleResearches() {
        return guide.researches().all().stream().toList();
    }

    public boolean isResearchUnlocked(SlimefunItemId researchId) {
        return researchProgress().isUnlocked(researchId);
    }

    public boolean canAccessItem(SlimefunItemId itemId) {
        if (mode.isCheat()) {
            return true;
        }
        return researchProgress().canAccessItem(guide.researches(), itemId);
    }

    public Optional<Research> researchForItem(SlimefunItemId itemId) {
        return guide.researches().byUnlockedItem(itemId);
    }

    /**
     * Survival locked-group gate: every item in each locked-parent group must be accessible.
     * Cheat mode always opens.
     */
    public boolean canOpenGroup(ItemGroup group) {
        Objects.requireNonNull(group, "group");
        if (mode.isCheat() || !group.isLockedGroup()) {
            return true;
        }
        for (SlimefunItemId parentGroupId : group.lockedParents()) {
            Optional<ItemGroup> parent = guide.itemGroups().get(parentGroupId);
            if (parent.isEmpty() || !isGroupFullyUnlocked(parent.get())) {
                return false;
            }
        }
        return true;
    }

    /** True when every item in the group is research-accessible (or has no research). */
    public boolean isGroupFullyUnlocked(ItemGroup group) {
        Objects.requireNonNull(group, "group");
        for (SlimefunItemId itemId : group.items()) {
            if (!canAccessItem(itemId)) {
                return false;
            }
        }
        for (ItemGroup child : guide.itemGroups().childrenOf(group.id())) {
            if (!isGroupFullyUnlocked(child)) {
                return false;
            }
        }
        return true;
    }

    public boolean isWorldEnabled(String worldName) {
        return guide.worlds().isWorldEnabled(worldName);
    }

    private static boolean isSeasonVisible(ItemGroup group, int month) {
        return group.seasonMonth().isEmpty() || group.seasonMonth().getAsInt() == month;
    }

    /** Case-insensitive display-name / id substring search over registered items. */
    public List<SlimefunItemId> searchItemIds(Iterable<SlimefunItem> items) {
        String term = searchTerm == null ? "" : searchTerm.toLowerCase(Locale.ROOT);
        List<SlimefunItemId> matches = new ArrayList<>();
        if (term.isEmpty()) {
            return matches;
        }
        for (SlimefunItem item : items) {
            if (!item.isEnabled()) {
                continue;
            }
            String name = item.getDisplayName().toLowerCase(Locale.ROOT);
            String id = item.getId().toString().toLowerCase(Locale.ROOT);
            if (name.contains(term) || id.contains(term) || item.getId().path().toLowerCase(Locale.ROOT).contains(term)) {
                matches.add(item.getId());
            }
        }
        return matches;
    }

    public int pageCount(int totalEntries) {
        if (totalEntries <= 0) {
            return 1;
        }
        return (totalEntries - 1) / PAGE_SIZE + 1;
    }

    public <T> List<T> pageSlice(List<T> all) {
        int from = (page - 1) * PAGE_SIZE;
        if (from >= all.size()) {
            return List.of();
        }
        int to = Math.min(all.size(), from + PAGE_SIZE);
        return all.subList(from, to);
    }

    private void pushHistory() {
        history.add(new GuideHistoryEntry(pageType, focusId, page, searchTerm));
    }

    private void applyEntry(GuideHistoryEntry entry) {
        pageType = entry.pageType();
        focusId = entry.focusId().orElse(null);
        searchTerm = entry.searchTerm().orElse(null);
        page = entry.page();
        recipeIndex = 0;
    }
}
