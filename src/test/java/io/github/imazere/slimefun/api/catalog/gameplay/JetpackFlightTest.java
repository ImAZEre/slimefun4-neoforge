package io.github.imazere.slimefun.api.catalog.gameplay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.item.ItemCharge;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

class JetpackFlightTest {
    @Test
    void thrustsAndDrainsUpstreamCost() {
        SlimefunItemId id = SlimefunItemId.parse("slimefun:steel_jetpack");
        JetpackSpec spec = JetpackSpec.get(id).orElseThrow();
        ItemCharge charge = new ItemCharge(spec.capacity(), spec.capacity());

        Optional<JetpackFlight.ThrustResult> result = JetpackFlight.tryThrust(id, charge);
        assertTrue(result.isPresent());
        assertEquals(0.50, result.get().thrustY(), 1.0E-6);
        assertEquals(spec.capacity() - JetpackSpec.THRUST_COST, charge.stored(), 1.0E-4);
    }

    @Test
    void refusesWhenEmpty() {
        SlimefunItemId id = SlimefunItemId.parse("slimefun:duralumin_jetpack");
        ItemCharge charge = new ItemCharge(20f, 0f);
        assertTrue(JetpackFlight.tryThrust(id, charge).isEmpty());
    }
}
