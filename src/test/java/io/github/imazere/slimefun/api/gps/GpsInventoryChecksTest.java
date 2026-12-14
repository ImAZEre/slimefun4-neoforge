package io.github.imazere.slimefun.api.gps;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;

import net.minecraft.world.item.ItemStack;

class GpsInventoryChecksTest {
    @Test
    void emergencyIdMatchesCatalogPath() {
        assertEquals("gps_emergency_transmitter", GpsInventoryChecks.EMERGENCY_TRANSMITTER.path());
    }

    @Test
    void emptyStackIsNotTransmitter() {
        assertFalse(GpsInventoryChecks.isEmergencyTransmitter(ItemStack.EMPTY));
    }
}