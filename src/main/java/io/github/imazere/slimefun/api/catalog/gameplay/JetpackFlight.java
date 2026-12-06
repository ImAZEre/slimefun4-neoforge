package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.Objects;
import java.util.Optional;

import io.github.imazere.slimefun.api.item.ItemCharge;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Logical jetpack thrust step mirroring upstream {@code JetpackTask}.
 *
 * <p>Crouch-to-use drains {@link JetpackSpec#THRUST_COST} and yields a velocity with Y =
 * thrust and a small look-direction boost applied by the NeoForge bridge.
 */
public final class JetpackFlight {
    private JetpackFlight() {}

    public record ThrustResult(double thrustY, double lookBoost, float chargeRemaining) {}

    /**
     * Attempts one thrust tick for the given jetpack id against {@code charge}.
     *
     * @return empty when the id is not a jetpack or charge is insufficient
     */
    public static Optional<ThrustResult> tryThrust(SlimefunItemId jetpackId, ItemCharge charge) {
        Objects.requireNonNull(jetpackId, "jetpackId");
        Objects.requireNonNull(charge, "charge");
        Optional<JetpackSpec> spec = JetpackSpec.get(jetpackId);
        if (spec.isEmpty()) {
            return Optional.empty();
        }
        if (!charge.remove(JetpackSpec.THRUST_COST)) {
            return Optional.empty();
        }
        double thrust = spec.get().thrust();
        return Optional.of(new ThrustResult(thrust, 0.2d, charge.stored()));
    }
}
