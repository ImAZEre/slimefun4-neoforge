package io.github.imazere.slimefun.api.gps;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

import org.junit.jupiter.api.Test;

class GpsWaypointStoreTest {
    @Test
    void roundTripsOwnerBlob() {
        GpsWaypointStore store = new GpsWaypointStore();
        UUID owner = UUID.randomUUID();
        store.put(owner, new GpsWaypointStore.Waypoint("home", "minecraft:overworld", 1, 64, 2));
        store.put(owner, new GpsWaypointStore.Waypoint("base", "minecraft:the_nether", 3, 70, 4));
        String blob = store.encodeOwner(owner);

        GpsWaypointStore restored = new GpsWaypointStore();
        restored.decodeOwner(owner, blob);
        assertEquals(2, restored.list(owner).size());
        assertTrue(restored.get(owner, "home").isPresent());
        assertEquals(64, restored.get(owner, "home").orElseThrow().y());
    }
}
