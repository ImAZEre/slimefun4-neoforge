package io.github.imazere.slimefun.api.guide;

/**
 * Guide presentation mode — mirrors upstream {@code SlimefunGuideMode}.
 */
public enum GuideMode {
    /** Standard guide: research gates + recipe pages. */
    SURVIVAL,
    /** Admin guide: click gives items (when permitted). */
    CHEAT;

    public boolean isSurvival() {
        return this == SURVIVAL;
    }

    public boolean isCheat() {
        return this == CHEAT;
    }

    public static GuideMode fromToken(String token) {
        if (token == null || token.isBlank()) {
            return SURVIVAL;
        }
        String normalized = token.trim().toLowerCase();
        if (normalized.equals("cheat") || normalized.equals("cheat_mode")) {
            return CHEAT;
        }
        return SURVIVAL;
    }

    public String token() {
        return this == CHEAT ? "cheat" : "survival";
    }
}
