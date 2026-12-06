package io.github.imazere.slimefun.api.catalog.gameplay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.energy.EnergyNode;
import io.github.imazere.slimefun.api.energy.EnergyNodeType;
import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.machine.MachineLocation;

class ChargingBenchLogicTest {
    @Test
    void chargesJetpackInInputSlot() {
        SlimefunApi api = SlimefunApi.createDefault();
        CoreMachineMenus.register(api);
        SlimefunItemId benchId = SlimefunItemId.parse("slimefun:charging_bench");
        MachineLocation loc = MachineLocation.of("minecraft:overworld", 0, 64, 0);
        BlockMenu menu = api.menus().create(loc, benchId);
        SlimefunItemId jetpack = SlimefunItemId.parse("slimefun:duralumin_jetpack");
        menu.set(10, LogicalItemStack.ofSlimefun(jetpack, 1).withCharge(0f));

        EnergyNode energy = EnergyNode.create(EnergyNodeType.CONSUMER, 128L);
        energy.setStored(128L);
        ChargingBenchLogic logic =
                new ChargingBenchLogic("charging_bench", energy, 10L, () -> Optional.of(menu));

        assertTrue(logic.tick() > 0);
        assertEquals(5.0, menu.get(10).itemCharge().orElseThrow(), 1.0E-4);
        assertTrue(logic.chargedTicks() >= 1);
    }
}
