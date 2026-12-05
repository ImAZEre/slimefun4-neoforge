package io.github.imazere.slimefun.api.fluid;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FluidNetworkTest {
    @Test
    void transferBetweenConnectedTanks() {
        FluidNetwork network = new FluidNetwork();
        FluidTank a = FluidTank.create(1000);
        FluidTank b = FluidTank.create(500);
        network.addTank(a);
        network.addTank(b);
        network.connect(a.id(), b.id());

        assertEquals(200, a.insert(FluidStack.water(200)));
        long moved = network.transfer(a.id(), b.id(), 80);

        assertEquals(80, moved);
        assertEquals(120, a.storedMb());
        assertEquals(80, b.storedMb());
        assertTrue(network.areConnected(a.id(), b.id()));
    }

    @Test
    void rejectedWhenFluidFilterMismatch() {
        FluidTank tank = FluidTank.create(1000, "minecraft:lava");
        assertEquals(0, tank.insert(FluidStack.water(50)));
        assertEquals(50, tank.insert(FluidStack.lava(50)));
    }
}
