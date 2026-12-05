package io.github.imazere.slimefun.api.food;

import java.util.Objects;

/**
 * Potion-like effect applied when a food item is eaten.
 *
 * @param potionId registry id (e.g. {@code minecraft:regeneration})
 * @param durationTicks effect duration
 * @param amplifier potion amplifier (0 = level I)
 * @param chance probability in {@code [0, 1]}
 */
public record FoodEffect(String potionId, int durationTicks, int amplifier, float chance) {
    public FoodEffect {
        Objects.requireNonNull(potionId, "potionId");
        String trimmed = potionId.trim();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException("potionId must not be blank");
        }
        potionId = trimmed;
        if (durationTicks < 0) {
            throw new IllegalArgumentException("durationTicks must be >= 0");
        }
        if (amplifier < 0) {
            throw new IllegalArgumentException("amplifier must be >= 0");
        }
        if (chance < 0f || chance > 1f) {
            throw new IllegalArgumentException("chance must be in [0, 1]");
        }
    }

    public static FoodEffect of(String potionId, int durationTicks, int amplifier) {
        return new FoodEffect(potionId, durationTicks, amplifier, 1.0f);
    }
}
