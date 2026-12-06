package io.github.imazere.slimefun.api.fluid;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FluidNetworkPressureTest {
    @Test
    void multiHopTransferAppliesPipeLoss() {
        FluidNetwork network = new FluidNetwork();
        FluidTank a = FluidTank.create(10_000);
        FluidTank b = FluidTank.create(10_000);
        FluidTank c = FluidTank.create(10_000);
        network.addTank(a);
        network.addTank(b);
        network.addTank(c);
        network.connect(a.id(), b.id(), FluidPipeProperties.PIPE);
        network.connect(b.id(), c.id(), FluidPipeProperties.PIPE);

        a.insert(FluidStack.water(1_000));
        FluidTransferResult result = network.transferAlongPath(a.id(), c.id(), 500);

        assertEquals(2, result.hops());
        assertTrue(result.extractedMb() > 0);
        assertTrue(result.lostMb() > 0);
        assertEquals(result.extractedMb(), result.deliveredMb() + result.lostMb());
        assertEquals(result.deliveredMb(), c.storedMb());
    }

    @Test
    void pressureLimitsFlowTowardHigherPressureSink() {
        FluidNetwork network = new FluidNetwork();
        FluidTank source = FluidTank.create(1_000);
        FluidTank sink = FluidTank.create(1_000);
        network.addTank(source);
        network.addTank(sink);
        network.connect(source.id(), sink.id(), FluidPipeProperties.DEFAULT);

        source.insert(FluidStack.water(200));
        sink.insert(FluidStack.water(800));

        FluidTransferResult blocked = network.transferWithPressure(source.id(), sink.id(), 100);
        assertEquals(0, blocked.deliveredMb());

        FluidTransferResult downhill = network.transferWithPressure(sink.id(), source.id(), 100);
        assertTrue(downhill.deliveredMb() > 0);
    }

    @Test
    void disconnectRemovesReachability() {
        FluidNetwork network = new FluidNetwork();
        FluidTank a = FluidTank.create(100);
        FluidTank b = FluidTank.create(100);
        network.addTank(a);
        network.addTank(b);
        network.connect(a.id(), b.id(), FluidPipeProperties.PIPE);
        assertTrue(network.areReachable(a.id(), b.id()));
        assertTrue(network.disconnect(a.id(), b.id()));
        assertEquals(0, network.edgeCount());
        assertTrue(network.findShortestPath(a.id(), b.id()).isEmpty());
    }
}
