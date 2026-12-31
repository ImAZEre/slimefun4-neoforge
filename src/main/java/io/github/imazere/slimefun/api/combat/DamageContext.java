package io.github.imazere.slimefun.api.combat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Mutable damage event for addon listeners (amount may be scaled; cancel to drop the hit).
 */
public final class DamageContext {
    private final UUID attackerId;
    private final UUID targetId;
    private final SlimefunItemId weaponId;
    private final SlimefunItemId projectileId;
    private final DamageType type;
    private float amount;
    private boolean canceled;
    private final List<SlimefunItemId> wornArmorIds = new ArrayList<>();

    public DamageContext(
            UUID attackerId,
            UUID targetId,
            SlimefunItemId weaponId,
            SlimefunItemId projectileId,
            DamageType type,
            float amount) {
        this.attackerId = attackerId;
        this.targetId = Objects.requireNonNull(targetId, "targetId");
        this.weaponId = weaponId;
        this.projectileId = projectileId;
        this.type = Objects.requireNonNull(type, "type");
        if (amount < 0) {
            throw new IllegalArgumentException("amount must be >= 0");
        }
        this.amount = amount;
    }

    public Optional<UUID> attackerId() {
        return Optional.ofNullable(attackerId);
    }

    public UUID targetId() {
        return targetId;
    }

    public Optional<SlimefunItemId> weaponId() {
        return Optional.ofNullable(weaponId);
    }

    public Optional<SlimefunItemId> projectileId() {
        return Optional.ofNullable(projectileId);
    }

    public DamageType type() {
        return type;
    }

    public float amount() {
        return amount;
    }

    public void setAmount(float amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("amount must be >= 0");
        }
        this.amount = amount;
    }

    public boolean isCanceled() {
        return canceled;
    }

    public void cancel() {
        this.canceled = true;
    }

    public List<SlimefunItemId> wornArmorIds() {
        return Collections.unmodifiableList(wornArmorIds);
    }

    public void addWornArmor(SlimefunItemId pieceId) {
        if (pieceId != null) {
            wornArmorIds.add(pieceId);
        }
    }
}
