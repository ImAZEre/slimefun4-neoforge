package io.github.imazere.slimefun.api.gps;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.catalog.gameplay.GpsTransmitterLogic;
import io.github.imazere.slimefun.api.energy.EnergyNode;
import io.github.imazere.slimefun.api.energy.EnergyNodeType;

class GpsComplexityPoolTest {
    @Test
    void transmitterContributesAndTeleportConsumes() {
        GpsComplexityPool pool = new GpsComplexityPool();
        UUID owner = UUID.randomUUID();
        EnergyNode energy = EnergyNode.create(EnergyNodeType.CONSUMER, 64L);
        energy.insert(64L);

        GpsTransmitterLogic logic = new GpsTransmitterLogic(
                "gps_transmitter",
                energy,
                1L,
                GpsComplexityPool.contributionForTransmitter("gps_transmitter"),
                pool,
                () -> Optional.of(owner));

        assertEquals(1, logic.tick());
        assertEquals(1L, pool.get(owner));
        assertTrue(pool.consume(owner, 1L));
        assertEquals(0L, pool.get(owner));
        assertFalse(pool.consume(owner, 1L));
    }

    @Test
    void teleportCostScalesWithDistance() {
        GpsWaypointStore.Waypoint near =
                new GpsWaypointStore.Waypoint("a", "minecraft:overworld", 10, 64, 10);
        assertEquals(10L, GpsComplexityPool.teleportCost(near, 10, 64, 10));
        GpsWaypointStore.Waypoint far =
                new GpsWaypointStore.Waypoint("b", "minecraft:overworld", 210, 64, 10);
        assertEquals(50L, GpsComplexityPool.teleportCost(far, 10, 64, 10));
    }
}
