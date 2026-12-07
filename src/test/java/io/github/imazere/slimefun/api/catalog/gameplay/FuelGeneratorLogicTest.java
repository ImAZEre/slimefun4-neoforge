package io.github.imazere.slimefun.api.catalog.gameplay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.energy.EnergyNode;
import io.github.imazere.slimefun.api.energy.EnergyNodeType;
import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.inventory.BlockMenuPreset;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

class FuelGeneratorLogicTest {
    @Test
    void burnsFuelThenProducesEnergy() {
        EnergyNode energy = EnergyNode.create(EnergyNodeType.GENERATOR, 64L);
        BlockMenu menu = new BlockMenu(BlockMenuPreset.builder(SlimefunItemId.parse("slimefun:coal_generator"))
                .title("coal")
                .rows(3)
                .inputSlots(10)
                .outputSlots(14)
                .build());
        menu.set(10, LogicalItemStack.ofVanilla("minecraft:coal", 2));
        FuelGeneratorLogic logic = new FuelGeneratorLogic(
                "coal_generator",
                energy,
                8L,
                3,
                Set.of("minecraft:coal"),
                () -> Optional.of(menu));

        assertEquals(1, logic.tick());
        assertTrue(energy.stored() >= 8);
        assertEquals(1, menu.get(10).count());
        assertEquals(1, logic.fuelsBurned());
        assertEquals(2, logic.burnRemaining());
    }
}
