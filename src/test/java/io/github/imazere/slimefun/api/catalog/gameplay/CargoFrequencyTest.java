package io.github.imazere.slimefun.api.catalog.gameplay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.inventory.BlockMenuPreset;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.inventory.MenuSlotRole;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.machine.MachineLocation;
import io.github.imazere.slimefun.api.network.NetworkChannelType;
import io.github.imazere.slimefun.api.network.WirelessEndpoint;
import io.github.imazere.slimefun.api.network.WirelessNetwork;

class CargoFrequencyTest {
    @Test
    void managerIgnoresDifferentFrequencyEndpoints() {
        WirelessNetwork wireless = new WirelessNetwork();
        MachineLocation inLoc = MachineLocation.of("minecraft:overworld", 0, 64, 0);
        MachineLocation outLoc = MachineLocation.of("minecraft:overworld", 2, 64, 0);
        MachineLocation mgrLoc = MachineLocation.of("minecraft:overworld", 1, 64, 0);

        WirelessEndpoint input = WirelessEndpoint.create(inLoc, NetworkChannelType.ITEM, WirelessEndpoint.Role.INPUT);
        input.setFrequency(3);
        WirelessEndpoint output =
                WirelessEndpoint.create(outLoc, NetworkChannelType.ITEM, WirelessEndpoint.Role.OUTPUT);
        output.setFrequency(3);
        WirelessEndpoint manager = WirelessEndpoint.create(
                mgrLoc, NetworkChannelType.ITEM, WirelessEndpoint.Role.BIDIRECTIONAL);
        manager.setFrequency(0);
        wireless.addEndpoint(input);
        wireless.addEndpoint(output);
        wireless.addEndpoint(manager);

        BlockMenu inMenu = ioMenu(SlimefunItemId.parse("slimefun:cargo_node_input"));
        BlockMenu outMenu = ioMenu(SlimefunItemId.parse("slimefun:cargo_node_output"));
        BlockMenu mgrMenu = ioMenu(SlimefunItemId.parse("slimefun:cargo_manager"));
        inMenu.set(14, LogicalItemStack.ofSlimefun(SlimefunItemId.parse("slimefun:aluminum_ingot"), 8));

        CargoNetworkLogic logic = new CargoNetworkLogic(
                "cargo_manager",
                CargoNetworkLogic.Mode.MANAGER,
                wireless,
                manager,
                null,
                () -> Optional.of(mgrMenu),
                loc -> {
                    if (loc.equals(inLoc)) {
                        return Optional.of(inMenu);
                    }
                    if (loc.equals(outLoc)) {
                        return Optional.of(outMenu);
                    }
                    return Optional.of(mgrMenu);
                });
        for (int i = 0; i < 5; i++) {
            logic.tick();
        }
        assertTrue(input.channelId().isEmpty());
        assertEquals(8, inMenu.get(14).count());

        manager.setFrequency(3);
        for (int i = 0; i < 5; i++) {
            logic.tick();
        }
        assertTrue(logic.transfers() > 0);
        assertTrue(outMenu.get(10).count() > 0);
    }

    private static BlockMenu ioMenu(SlimefunItemId id) {
        return new BlockMenu(BlockMenuPreset.builder(id)
                .title(id.path())
                .rows(3)
                .inputSlots(10, 11, 12)
                .outputSlots(14, 15, 16)
                .slot(13, MenuSlotRole.DECORATION)
                .build());
    }
}
