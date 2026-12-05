package io.github.imazere.slimefun.api.energy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class EnergyNodeSetStoredTest {
    @Test
    void setStoredRoundTrip() {
        EnergyNode node = EnergyNode.create(EnergyNodeType.CAPACITOR, 100);
        node.setStored(42);
        assertEquals(42, node.stored());
        node.setStored(0);
        assertEquals(0, node.stored());
    }

    @Test
    void setStoredRejectsOutOfRange() {
        EnergyNode node = EnergyNode.create(EnergyNodeType.CAPACITOR, 10);
        assertThrows(IllegalArgumentException.class, () -> node.setStored(-1));
        assertThrows(IllegalArgumentException.class, () -> node.setStored(11));
    }
}
