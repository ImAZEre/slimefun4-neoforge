package io.github.imazere.slimefun.api.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.machine.MachineLocation;

class WirelessAndStorageNetworkTest {
    @Test
    void bindsEndpointsAndTransfersStorage() {
        WirelessNetwork wireless = new WirelessNetwork();
        var channel = wireless.createChannel("tesseract-a", NetworkChannelType.ITEM);
        WirelessEndpoint input = WirelessEndpoint.create(
                MachineLocation.of("minecraft:overworld", 0, 64, 0),
                NetworkChannelType.ITEM,
                WirelessEndpoint.Role.INPUT);
        WirelessEndpoint output = WirelessEndpoint.create(
                MachineLocation.of("minecraft:overworld", 10, 64, 10),
                NetworkChannelType.ITEM,
                WirelessEndpoint.Role.OUTPUT);
        wireless.addEndpoint(input);
        wireless.addEndpoint(output);
        wireless.bind(input.id(), channel.id());
        wireless.bind(output.id(), channel.id());
        assertEquals(1, wireless.inputsOn(channel.id()).size());
        assertEquals(1, wireless.outputsOn(channel.id()).size());

        StorageNetwork storage = StorageNetwork.create(100);
        LogicalItemStack stack = LogicalItemStack.ofSlimefun(SlimefunItemId.parse("slimefun:ingot"), 40);
        assertEquals(40, storage.insert(stack));
        assertEquals(25, storage.extract(stack, 25).count());
        assertEquals(15, storage.stored());
        assertTrue(storage.find(stack).isPresent());
    }
}
