package io.github.imazere.slimefun.api.catalog.gameplay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.energy.EnergyNode;
import io.github.imazere.slimefun.api.energy.EnergyNodeType;
import io.github.imazere.slimefun.api.fluid.FluidTank;
import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.inventory.BlockMenuPreset;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.machine.MachineLocation;

class FluidPumpLogicTest {
    @Test
    void drainsBucketIntoTank() {
        EnergyNode energy = EnergyNode.create(EnergyNodeType.CONSUMER, 128L);
        energy.insert(128L);
        FluidTank tank = FluidTank.create(8000L);
        BlockMenu menu = new BlockMenu(BlockMenuPreset.builder(SlimefunItemId.parse("slimefun:fluid_pump"))
                .title("pump")
                .rows(3)
                .inputSlots(10)
                .outputSlots(14)
                .build());
        menu.set(10, LogicalItemStack.ofVanilla("minecraft:water_bucket", 1));
        MachineLocation loc = MachineLocation.of("minecraft:overworld", 0, 64, 0);

        FluidPumpLogic logic = new FluidPumpLogic(
                "fluid_pump",
                energy,
                8L,
                1,
                () -> Optional.of(menu),
                () -> Optional.of(tank),
                () -> loc,
                (origin, t) -> 0L);

        assertEquals(1, logic.tick());
        assertEquals(1, logic.pumped());
        assertTrue(menu.get(10).isEmpty());
        assertEquals(1000L, tank.storedMb());
        assertEquals("minecraft:bucket", menu.get(14).vanillaItemId().orElse(""));
    }
}
