package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.Objects;

/**
 * Loader-agnostic potion effect descriptor (upstream Bukkit {@code PotionEffect}).
 *
 * <p>Duration is in ticks; amplifier is 0-based (strength 3 ⇒ amplifier 2).
 */
public final class TalismanEffect {
    private final String effectId;
    private final int durationTicks;
    private final int amplifier;

    public TalismanEffect(String effectId, int durationTicks, int amplifier) {
        this.effectId = Objects.requireNonNull(effectId, "effectId").trim();
        if (this.effectId.isEmpty()) {
            throw new IllegalArgumentException("effectId must not be blank");
        }
        if (durationTicks < 0) {
            throw new IllegalArgumentException("durationTicks must be >= 0");
        }
        if (amplifier < 0) {
            throw new IllegalArgumentException("amplifier must be >= 0");
        }
        this.durationTicks = durationTicks;
        this.amplifier = amplifier;
    }

    public String effectId() {
        return effectId;
    }

    public int durationTicks() {
        return durationTicks;
    }

    public int amplifier() {
        return amplifier;
    }
}
