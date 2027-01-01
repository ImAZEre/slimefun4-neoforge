package io.github.imazere.slimefun.api.food;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Hunger / saturation / effect payload attached to a Slimefun food item.
 */
public final class FoodComponent {
    private final SlimefunItemId itemId;
    private final int nutrition;
    private final float saturation;
    private final boolean alwaysEdible;
    private final int eatSeconds;
    private final float consumeSeconds;
    private final List<FoodEffect> effects;

    private FoodComponent(
            SlimefunItemId itemId,
            int nutrition,
            float saturation,
            boolean alwaysEdible,
            int eatSeconds,
            float consumeSeconds,
            List<FoodEffect> effects) {
        this.itemId = Objects.requireNonNull(itemId, "itemId");
        if (nutrition < 0) {
            throw new IllegalArgumentException("nutrition must be >= 0");
        }
        if (saturation < 0) {
            throw new IllegalArgumentException("saturation must be >= 0");
        }
        if (eatSeconds < 0) {
            throw new IllegalArgumentException("eatSeconds must be >= 0");
        }
        if (consumeSeconds <= 0) {
            throw new IllegalArgumentException("consumeSeconds must be > 0");
        }
        this.nutrition = nutrition;
        this.saturation = saturation;
        this.alwaysEdible = alwaysEdible;
        this.eatSeconds = eatSeconds;
        this.consumeSeconds = consumeSeconds;
        this.effects = List.copyOf(effects);
    }

    public static Builder builder(SlimefunItemId itemId) {
        return new Builder(itemId);
    }

    public SlimefunItemId itemId() {
        return itemId;
    }

    public int nutrition() {
        return nutrition;
    }

    public float saturation() {
        return saturation;
    }

    public boolean alwaysEdible() {
        return alwaysEdible;
    }

    public int eatSeconds() {
        return eatSeconds;
    }

  /** Vanilla eat / drink duration in seconds (upstream foods use 1.6s). */
    public float consumeSeconds() {
        return consumeSeconds;
    }

    public List<FoodEffect> effects() {
        return effects;
    }

    public static final class Builder {
        private final SlimefunItemId itemId;
        private int nutrition = 0;
        private float saturation = 0f;
        private boolean alwaysEdible = false;
        private int eatSeconds = 1;
        private float consumeSeconds = 1.6f;
        private final List<FoodEffect> effects = new ArrayList<>();

        private Builder(SlimefunItemId itemId) {
            this.itemId = Objects.requireNonNull(itemId, "itemId");
        }

        public Builder nutrition(int nutrition) {
            if (nutrition < 0) {
                throw new IllegalArgumentException("nutrition must be >= 0");
            }
            this.nutrition = nutrition;
            return this;
        }

        public Builder saturation(float saturation) {
            if (saturation < 0) {
                throw new IllegalArgumentException("saturation must be >= 0");
            }
            this.saturation = saturation;
            return this;
        }

        public Builder alwaysEdible(boolean alwaysEdible) {
            this.alwaysEdible = alwaysEdible;
            return this;
        }

        public Builder eatSeconds(int eatSeconds) {
            if (eatSeconds < 0) {
                throw new IllegalArgumentException("eatSeconds must be >= 0");
            }
            this.eatSeconds = eatSeconds;
            return this;
        }

        public Builder consumeSeconds(float consumeSeconds) {
            if (consumeSeconds <= 0) {
                throw new IllegalArgumentException("consumeSeconds must be > 0");
            }
            this.consumeSeconds = consumeSeconds;
            return this;
        }

        public Builder effect(FoodEffect effect) {
            effects.add(Objects.requireNonNull(effect, "effect"));
            return this;
        }

        public FoodComponent build() {
            return new FoodComponent(
                    itemId, nutrition, saturation, alwaysEdible, eatSeconds, consumeSeconds, effects);
        }
    }
}
