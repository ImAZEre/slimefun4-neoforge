package io.github.imazere.slimefun.api.network;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.machine.MachineLocation;

class WirelessTransferTest {
    @Test
    void transferAllMovesBetweenEndpoints() {
        WirelessNetwork network = new WirelessNetwork();
        var channel = network.createChannel("pipe", NetworkChannelType.ITEM);
        WirelessEndpoint in = WirelessEndpoint.create(
                MachineLocation.of("minecraft:overworld", 0, 64, 0),
                NetworkChannelType.ITEM,
                WirelessEndpoint.Role.INPUT);
        WirelessEndpoint out = WirelessEndpoint.create(
                MachineLocation.of("minecraft:overworld", 8, 64, 0),
                NetworkChannelType.ITEM,
                WirelessEndpoint.Role.OUTPUT);
        network.addEndpoint(in);
        network.addEndpoint(out);
        network.bind(in.id(), channel.id());
        network.bind(out.id(), channel.id());

        AtomicLong calls = new AtomicLong();
        long moved = WirelessTransfer.transferAll(network, channel.id(), (from, to) -> {
            assertEquals(in.id(), from);
            assertEquals(out.id(), to);
            calls.incrementAndGet();
            return 3L;
        });
        assertEquals(3L, moved);
        assertEquals(1L, calls.get());
    }
}
