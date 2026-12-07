package io.github.imazere.slimefun.api.guide;

import java.util.Objects;
import java.util.Optional;

import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * One navigable guide page snapshot (upstream {@code GuideEntry} analogue).
 */
public final class GuideHistoryEntry {
    private final GuidePageType pageType;
    private final SlimefunItemId focusId;
    private final int page;
    private final String searchTerm;

    public GuideHistoryEntry(
            GuidePageType pageType, SlimefunItemId focusId, int page, String searchTerm) {
        this.pageType = Objects.requireNonNull(pageType, "pageType");
        this.focusId = focusId;
        this.page = Math.max(1, page);
        this.searchTerm = searchTerm;
    }

    public static GuideHistoryEntry of(GuidePageType pageType) {
        return new GuideHistoryEntry(pageType, null, 1, null);
    }

    public GuidePageType pageType() {
        return pageType;
    }

    public Optional<SlimefunItemId> focusId() {
        return Optional.ofNullable(focusId);
    }

    public int page() {
        return page;
    }

    public Optional<String> searchTerm() {
        return Optional.ofNullable(searchTerm);
    }
}
