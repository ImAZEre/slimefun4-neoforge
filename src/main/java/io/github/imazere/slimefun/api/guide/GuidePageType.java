package io.github.imazere.slimefun.api.guide;

/**
 * Logical guide book pages (upstream ChestMenu surfaces).
 */
public enum GuidePageType {
    /** Paginated root item groups (upstream main menu). */
    HOME,
    /** Items (and nested subgroups) inside one group. */
    GROUP,
    /** Research unlock detail (optional; unlock also works from locked tiles). */
    RESEARCH_LIST,
    RESEARCH,
    /** Recipe / item detail page. */
    ITEM,
    /** Search results. */
    SEARCH,
    /** Guide settings (mode toggle, etc.). */
    SETTINGS
}
