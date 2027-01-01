package io.github.imazere.slimefun.api.catalog.gameplay;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.energy.EnergyNode;
import io.github.imazere.slimefun.api.energy.EnergyNodeType;
import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.machine.MachineLocation;

class GrowthAcceleratorLogicTest {
    @Test
    void acceleratesWhenPowered() {
        SlimefunApi api = SlimefunApi.createDefault();
        CoreMachineMenus.register(api);
        EnergyNode energy = EnergyNode.create(EnergyNodeType.CONSUMER, 128L);
        energy.insert(128L);
        MachineLocation loc = MachineLocation.of("minecraft:overworld", 0, 64, 0);
        SlimefunItemId machineId = SlimefunItemId.parse("slimefun:crop_growth_accelerator");
        BlockMenu blockMenu = api.menus().create(loc, machineId);
        blockMenu.set(
                10,
                LogicalItemStack.ofSlimefun(SlimefunItemId.parse("slimefun:fertilizer_wheat"), 4));
        AtomicInteger calls = new AtomicInteger();
        GrowthAcceleratorLogic logic = new GrowthAcceleratorLogic(
                "crop_growth_accelerator",
                energy,
                10L,
                2,
                3,
                GrowthAcceleratorLogic.Mode.CROP,
                () -> Optional.of(blockMenu),
                () -> loc,
                (origin, radius, mode) -> {
                    calls.incrementAndGet();
                    assertEquals(3, radius);
                    assertEquals(GrowthAcceleratorLogic.Mode.CROP, mode);
                    return 2;
                });

        for (int i = 0; i < 2; i++) {
            logic.tick();
        }
        assertEquals(1, calls.get());
        assertEquals(2, logic.accelerated());
    }
}