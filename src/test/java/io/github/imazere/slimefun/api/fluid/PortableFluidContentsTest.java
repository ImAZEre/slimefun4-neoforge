package io.github.imazere.slimefun.api.fluid;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class PortableFluidContentsTest {
    @Test
    void drainIntoAndFillFromTank() {
        PortableFluidContents portable = PortableFluidContents.create(1_000, "minecraft:water");
        FluidTank tank = FluidTank.create(2_000, "minecraft:water");
        portable.insert(FluidStack.water(400));

        assertEquals(300, portable.drainInto(tank, 300));
        assertEquals(100, portable.storedMb());
        assertEquals(300, tank.storedMb());

        assertEquals(100, portable.fillFrom(tank, 100));
        assertEquals(200, portable.storedMb());
        assertEquals(200, tank.storedMb());
    }
}
