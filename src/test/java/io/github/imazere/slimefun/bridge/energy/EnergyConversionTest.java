package io.github.imazere.slimefun.bridge.energy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class EnergyConversionTest {
    @Test
    void defaultOneToOne() {
        EnergyConversion conversion = EnergyConversion.defaults();
        assertEquals(1, conversion.fePerSf());
        assertEquals(40, conversion.toFe(40));
        assertEquals(40, conversion.toSf(40));
        assertEquals(0, conversion.leftoverFe(40));
    }

    @Test
    void customRatio() {
        EnergyConversion conversion = new EnergyConversion(10);
        assertEquals(250, conversion.toFe(25));
        assertEquals(2, conversion.toSf(29));
        assertEquals(9, conversion.leftoverFe(29));
    }

    @Test
    void clampsToIntMax() {
        EnergyConversion conversion = new EnergyConversion(2);
        assertEquals(Integer.MAX_VALUE, conversion.toFe(Integer.MAX_VALUE));
    }

    @Test
    void rejectsInvalid() {
        assertThrows(IllegalArgumentException.class, () -> new EnergyConversion(0));
        EnergyConversion conversion = EnergyConversion.defaults();
        assertThrows(IllegalArgumentException.class, () -> conversion.toFe(-1));
        assertThrows(IllegalArgumentException.class, () -> conversion.toSf(-1));
    }
}
