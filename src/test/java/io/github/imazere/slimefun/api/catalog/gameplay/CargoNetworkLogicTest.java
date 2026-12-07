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
        CargoNetworkLogic logic = managerLogic(wireless, manager, storage, inLoc, outLoc, mgrLoc, inMenu, outMenu, mgrMenu);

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
    void managerHonoursDestinationFilterTemplate() {
        WirelessNetwork wireless = new WirelessNetwork();
        MachineLocation inLoc = MachineLocation.of("minecraft:overworld", 10, 64, 0);
        MachineLocation outLoc = MachineLocation.of("minecraft:overworld", 12, 64, 0);
        MachineLocation mgrLoc = MachineLocation.of("minecraft:overworld", 11, 64, 0);

        WirelessEndpoint input = WirelessEndpoint.create(inLoc, NetworkChannelType.ITEM, WirelessEndpoint.Role.INPUT);
        WirelessEndpoint output =
                WirelessEndpoint.create(outLoc, NetworkChannelType.ITEM, WirelessEndpoint.Role.OUTPUT);
        WirelessEndpoint manager = WirelessEndpoint.create(
                mgrLoc, NetworkChannelType.ITEM, WirelessEndpoint.Role.BIDIRECTIONAL);
        wireless.addEndpoint(input);
        wireless.addEndpoint(output);
        wireless.addEndpoint(manager);

        BlockMenu inMenu = ioMenu(SlimefunItemId.parse("slimefun:cargo_node_input"));
        BlockMenu outMenu = ioMenu(SlimefunItemId.parse("slimefun:cargo_node_output_advanced"));
        BlockMenu mgrMenu = ioMenu(SlimefunItemId.parse("slimefun:cargo_manager"));
        SlimefunItemId aluminum = SlimefunItemId.parse("slimefun:aluminum_ingot");
        SlimefunItemId copper = SlimefunItemId.parse("slimefun:copper_ingot");
        inMenu.set(14, LogicalItemStack.ofSlimefun(aluminum, 8));
        // Last INPUT (12) = whitelist template — only copper allowed.
        outMenu.set(12, LogicalItemStack.ofSlimefun(copper, 1));

        CargoNetworkLogic logic =
                managerLogic(wireless, manager, null, inLoc, outLoc, mgrLoc, inMenu, outMenu, mgrMenu);
        for (int i = 0; i < 5; i++) {
            logic.tick();
        }
        assertEquals(8, inMenu.get(14).count());
        assertTrue(outMenu.get(10).isEmpty());
        assertEquals(0, logic.transfers());

        // Matching filter allows transfer.
        outMenu.set(12, LogicalItemStack.ofSlimefun(aluminum, 1));
        for (int i = 0; i < 5; i++) {
            logic.tick();
        }
        assertTrue(logic.transfers() > 0);
        assertTrue(outMenu.get(10).count() > 0);
        assertTrue(inMenu.get(14).count() < 8);
    }

    @Test
    void managerSkipsOtherDimensionEndpoints() {
        WirelessNetwork wireless = new WirelessNetwork();
        MachineLocation inLoc = MachineLocation.of("minecraft:the_nether", 0, 64, 0);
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
        inMenu.set(14, LogicalItemStack.ofSlimefun(SlimefunItemId.parse("slimefun:aluminum_ingot"), 6));

        CargoNetworkLogic logic =
                managerLogic(wireless, manager, null, inLoc, outLoc, mgrLoc, inMenu, outMenu, mgrMenu);
        for (int i = 0; i < 5; i++) {
            logic.tick();
        }
        assertTrue(input.channelId().isEmpty());
        assertTrue(output.channelId().isPresent());
        assertEquals(6, inMenu.get(14).count());
        assertEquals(0, logic.transfers());
    }

    @Test
    void managerRoundRobinsAcrossOutputs() {
        WirelessNetwork wireless = new WirelessNetwork();
        MachineLocation inLoc = MachineLocation.of("minecraft:overworld", 20, 64, 0);
        MachineLocation outA = MachineLocation.of("minecraft:overworld", 22, 64, 0);
        MachineLocation outB = MachineLocation.of("minecraft:overworld", 22, 64, 2);
        MachineLocation mgrLoc = MachineLocation.of("minecraft:overworld", 21, 64, 0);

        WirelessEndpoint input = WirelessEndpoint.create(inLoc, NetworkChannelType.ITEM, WirelessEndpoint.Role.INPUT);
        WirelessEndpoint outputA =
                WirelessEndpoint.create(outA, NetworkChannelType.ITEM, WirelessEndpoint.Role.OUTPUT);
        WirelessEndpoint outputB =
                WirelessEndpoint.create(outB, NetworkChannelType.ITEM, WirelessEndpoint.Role.OUTPUT);
        WirelessEndpoint manager = WirelessEndpoint.create(
                mgrLoc, NetworkChannelType.ITEM, WirelessEndpoint.Role.BIDIRECTIONAL);
        wireless.addEndpoint(input);
        wireless.addEndpoint(outputA);
        wireless.addEndpoint(outputB);
        wireless.addEndpoint(manager);

        BlockMenu inMenu = ioMenu(SlimefunItemId.parse("slimefun:cargo_node_input"));
        BlockMenu outMenuA = ioMenu(SlimefunItemId.parse("slimefun:cargo_node_output"));
        BlockMenu outMenuB = ioMenu(SlimefunItemId.parse("slimefun:cargo_node_output_advanced"));
        BlockMenu mgrMenu = ioMenu(SlimefunItemId.parse("slimefun:cargo_manager"));
        SlimefunItemId item = SlimefunItemId.parse("slimefun:aluminum_ingot");
        inMenu.set(14, LogicalItemStack.ofSlimefun(item, 32));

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
                    if (loc.equals(outA)) {
                        return Optional.of(outMenuA);
                    }
                    if (loc.equals(outB)) {
                        return Optional.of(outMenuB);
                    }
                    if (loc.equals(mgrLoc)) {
                        return Optional.of(mgrMenu);
                    }
                    return Optional.empty();
                });

        for (int i = 0; i < 4; i++) {
            logic.tick();
        }
        assertTrue(logic.transfers() > 0);
        assertTrue(outMenuA.get(10).count() > 0);
        assertTrue(outMenuB.get(10).count() > 0);
    }

    @Test
    void managerWithdrawsStorageBufferIntoOutputs() {
        WirelessNetwork wireless = new WirelessNetwork();
        MachineLocation outLoc = MachineLocation.of("minecraft:overworld", 32, 64, 0);
        MachineLocation mgrLoc = MachineLocation.of("minecraft:overworld", 31, 64, 0);

        WirelessEndpoint output =
                WirelessEndpoint.create(outLoc, NetworkChannelType.ITEM, WirelessEndpoint.Role.OUTPUT);
        WirelessEndpoint manager = WirelessEndpoint.create(
                mgrLoc, NetworkChannelType.ITEM, WirelessEndpoint.Role.BIDIRECTIONAL);
        wireless.addEndpoint(output);
        wireless.addEndpoint(manager);

        BlockMenu outMenu = ioMenu(SlimefunItemId.parse("slimefun:cargo_node_output"));
        BlockMenu mgrMenu = ioMenu(SlimefunItemId.parse("slimefun:cargo_manager"));
        StorageNetwork storage = StorageNetwork.create(10_000L);
        SlimefunItemId item = SlimefunItemId.parse("slimefun:copper_ingot");
        storage.insert(LogicalItemStack.ofSlimefun(item, 12));

        CargoNetworkLogic logic = new CargoNetworkLogic(
                "cargo_manager",
                CargoNetworkLogic.Mode.MANAGER,
                wireless,
                manager,
                storage,
                () -> Optional.of(mgrMenu),
                loc -> {
                    if (loc.equals(outLoc)) {
                        return Optional.of(outMenu);
                    }
                    if (loc.equals(mgrLoc)) {
                        return Optional.of(mgrMenu);
                    }
                    return Optional.empty();
                });

        assertTrue(logic.tick() > 0);
        assertTrue(outMenu.get(10).count() > 0);
        assertTrue(storage.stored() < 12);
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

    private static CargoNetworkLogic managerLogic(
            WirelessNetwork wireless,
            WirelessEndpoint manager,
            StorageNetwork storage,
            MachineLocation inLoc,
            MachineLocation outLoc,
            MachineLocation mgrLoc,
            BlockMenu inMenu,
            BlockMenu outMenu,
            BlockMenu mgrMenu) {
        return new CargoNetworkLogic(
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
