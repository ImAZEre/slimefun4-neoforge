package io.github.imazere.slimefun.api.catalog.gameplay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.item.ItemCharge;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

class JetBootsFlightTest {
    @Test
    void thrustsAndDrainsUpstreamCost() {
        SlimefunItemId id = SlimefunItemId.parse("slimefun:steel_jetboots");
        JetBootsSpec spec = JetBootsSpec.get(id).orElseThrow();
        ItemCharge charge = new ItemCharge(spec.capacity(), spec.capacity());

        Optional<JetBootsFlight.ThrustResult> result = JetBootsFlight.tryThrust(id, charge);
        assertTrue(result.isPresent());
        assertEquals(0.50, result.get().speed(), 1.0E-6);
        assertEquals(JetBootsFlight.GRAVITY_Y, result.get().gravityY(), 1.0E-6);
        assertEquals(spec.capacity() - JetBootsSpec.THRUST_COST, charge.stored(), 1.0E-4);
    }
}
