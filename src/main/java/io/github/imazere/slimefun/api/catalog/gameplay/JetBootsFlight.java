package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.Objects;
import java.util.Optional;

import io.github.imazere.slimefun.api.item.ItemCharge;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Logical jet-boots thrust step mirroring upstream {@code JetBootsTask}.
 *
 * <p>Drains {@link JetBootsSpec#THRUST_COST} and yields horizontal look-direction speed with a
 * fixed gravity Y of {@code 0.04}.
 */
public final class JetBootsFlight {
    public static final double GRAVITY_Y = 0.04d;

    private JetBootsFlight() {}

    public record ThrustResult(double speed, double gravityY, float chargeRemaining) {}

    public static Optional<ThrustResult> tryThrust(SlimefunItemId bootsId, ItemCharge charge) {
        Objects.requireNonNull(bootsId, "bootsId");
        Objects.requireNonNull(charge, "charge");
        Optional<JetBootsSpec> spec = JetBootsSpec.get(bootsId);
        if (spec.isEmpty()) {
            return Optional.empty();
        }
        if (!charge.remove(JetBootsSpec.THRUST_COST)) {
            return Optional.empty();
        }
        return Optional.of(new ThrustResult(spec.get().speed(), GRAVITY_Y, charge.stored()));
    }
}
