package io.github.imazere.slimefun.api.combat;

import java.util.Objects;

import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Logical projectile spawned by a Slimefun weapon (bow, launcher, etc.).
 */
public final class ProjectileDefinition {
    private final SlimefunItemId id;
    private final SlimefunItemId sourceItemId;
    private final float baseDamage;
    private final float speed;
    private final DamageType damageType;

    private ProjectileDefinition(
            SlimefunItemId id,
            SlimefunItemId sourceItemId,
            float baseDamage,
            float speed,
            DamageType damageType) {
        this.id = Objects.requireNonNull(id, "id");
        this.sourceItemId = Objects.requireNonNull(sourceItemId, "sourceItemId");
        if (baseDamage < 0) {
            throw new IllegalArgumentException("baseDamage must be >= 0");
        }
        if (speed < 0) {
            throw new IllegalArgumentException("speed must be >= 0");
        }
        this.baseDamage = baseDamage;
        this.speed = speed;
        this.damageType = Objects.requireNonNull(damageType, "damageType");
    }

    public static Builder builder(SlimefunItemId id) {
        return new Builder(id);
    }

    public SlimefunItemId id() {
        return id;
    }

    public SlimefunItemId sourceItemId() {
        return sourceItemId;
    }

    public float baseDamage() {
        return baseDamage;
    }

    public float speed() {
        return speed;
    }

    public DamageType damageType() {
        return damageType;
    }

    public static final class Builder {
        private final SlimefunItemId id;
        private SlimefunItemId sourceItemId;
        private float baseDamage = 1.0f;
        private float speed = 1.0f;
        private DamageType damageType = DamageType.PROJECTILE;

        private Builder(SlimefunItemId id) {
            this.id = Objects.requireNonNull(id, "id");
            this.sourceItemId = id;
        }

        public Builder sourceItem(SlimefunItemId sourceItemId) {
            this.sourceItemId = Objects.requireNonNull(sourceItemId, "sourceItemId");
            return this;
        }

        public Builder baseDamage(float baseDamage) {
            if (baseDamage < 0) {
                throw new IllegalArgumentException("baseDamage must be >= 0");
            }
            this.baseDamage = baseDamage;
            return this;
        }

        public Builder speed(float speed) {
            if (speed < 0) {
                throw new IllegalArgumentException("speed must be >= 0");
            }
            this.speed = speed;
            return this;
        }

        public Builder damageType(DamageType damageType) {
            this.damageType = Objects.requireNonNull(damageType, "damageType");
            return this;
        }

        public ProjectileDefinition build() {
            return new ProjectileDefinition(id, sourceItemId, baseDamage, speed, damageType);
        }
    }
}
