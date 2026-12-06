package io.github.imazere.slimefun.api.catalog.gameplay;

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
import io.github.imazere.slimefun.api.network.StorageNetwork;
import io.github.imazere.slimefun.api.network.WirelessEndpoint;
import io.github.imazere.slimefun.api.network.WirelessNetwork;

class CargoNetworkLogicTest {
    @Test
    void managerTransfersBetweenInputAndOutputMenus() {
        WirelessNetwork wireless = new WirelessNetwork();
        MachineLocation inLoc = MachineLocation.of("minecraft:overworld", 0, 64, 0);
        MachineLocation outLoc = MachineLocation.of("minecraft:overworld", 2, 64, 0);
        MachineLocation mgrLoc = MachineLocation.of("minecraft:overworld", 1, 64, 0);

        WirelessEndpoint input = WirelessEndpoint.create(inLoc, NetworkChannelType.ITEM, WirelessEndpoint.Role.INPUT);
        WirelessEndpoint output =
                WirelessEndpoint.create(outLoc, NetworkChannelType.ITEM, WirelessEndpoint.Role.OUTPUT);
        WirelessEndpoint manager = WirelessEndpoint.create(
                mgrLoc, NetworkChannelType.ITEM, WirelessEndpoint.Role.BIDIRECTIONAL);
        wireless.addEndpoint(input);
        wireless.addEndpoint(output);
        wireless.addEndpoint(manager);

        BlockMenu inMenu = ioMenu(SlimefunItemId.parse("slimefun:cargo_node_input"));
        BlockMenu outMenu = ioMenu(SlimefunItemId.parse("slimefun:cargo_node_output"));
        BlockMenu mgrMenu = ioMenu(SlimefunItemId.parse("slimefun:cargo_manager"));
        SlimefunItemId item = SlimefunItemId.parse("slimefun:aluminum_ingot");
        inMenu.set(14, LogicalItemStack.ofSlimefun(item, 10));

        StorageNetwork storage = StorageNetwork.create(10_000L);
        CargoNetworkLogic logic = new CargoNetworkLogic(
                "cargo_manager",
                CargoNetworkLogic.Mode.MANAGER,
                wireless,
                manager,
                storage,
                () -> Optional.of(mgrMenu),
                loc -> {
                    if (loc.equals(inLoc)) {
                        return Optional.of(inMenu);
                    }
                    if (loc.equals(outLoc)) {
                        return Optional.of(outMenu);
                    }
                    if (loc.equals(mgrLoc)) {
                        return Optional.of(mgrMenu);
                    }
                    return Optional.empty();
                });

        int worked = 0;
        for (int i = 0; i < 5; i++) {
            worked += logic.tick();
        }
        assertTrue(worked > 0);
        assertTrue(logic.transfers() > 0);
        assertTrue(outMenu.get(10).count() > 0 || storage.stored() > 0);
        assertTrue(inMenu.get(14).count() < 10);
    }

    @Test
    void trashVoidsMenuContents() {
        WirelessNetwork wireless = new WirelessNetwork();
        MachineLocation loc = MachineLocation.of("minecraft:overworld", 5, 64, 5);
        WirelessEndpoint endpoint =
                WirelessEndpoint.create(loc, NetworkChannelType.ITEM, WirelessEndpoint.Role.INPUT);
        wireless.addEndpoint(endpoint);
        BlockMenu menu = ioMenu(SlimefunItemId.parse("slimefun:trash_can_block"));
        menu.set(14, LogicalItemStack.ofSlimefun(SlimefunItemId.parse("slimefun:aluminum_ingot"), 4));

        CargoNetworkLogic trash = new CargoNetworkLogic(
                "trash_can_block",
                CargoNetworkLogic.Mode.TRASH,
                wireless,
                endpoint,
                null,
                () -> Optional.of(menu),
                l -> Optional.of(menu));
        assertTrue(trash.tick() > 0);
        assertTrue(menu.get(14).isEmpty());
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
