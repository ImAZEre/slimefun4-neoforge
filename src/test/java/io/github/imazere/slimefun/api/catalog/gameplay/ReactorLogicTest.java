package io.github.imazere.slimefun.api.catalog.gameplay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.energy.EnergyNode;
import io.github.imazere.slimefun.api.energy.EnergyNodeType;
import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.inventory.BlockMenuPreset;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

class ReactorLogicTest {
    @Test
    void ignitesWhenFuelAndCoolantPresent() {
        EnergyNode energy = EnergyNode.create(EnergyNodeType.GENERATOR, 512L);
        BlockMenu menu = new BlockMenu(BlockMenuPreset.builder(SlimefunItemId.parse("slimefun:nuclear_reactor"))
                .title("reactor")
                .rows(3)
                .inputSlots(10, 11)
                .outputSlots(14)
                .build());
        menu.set(10, LogicalItemStack.ofSlimefun(SlimefunItemId.parse("slimefun:uranium"), 2));
        menu.set(11, LogicalItemStack.ofSlimefun(SlimefunItemId.parse("slimefun:reactor_collant_cell"), 2));

        ReactorLogic logic = new ReactorLogic(
                "nuclear_reactor",
                energy,
                16L,
                2,
                Set.of("slimefun:uranium"),
                Set.of("slimefun:reactor_collant_cell"),
                Map.of(
                        "slimefun:uranium",
                        SlimefunItemId.parse("slimefun:neptunium"),
                        "slimefun:neptunium",
                        SlimefunItemId.parse("slimefun:plutonium")),
                () -> Optional.of(menu));

        assertEquals(1, logic.tick());
        assertTrue(energy.stored() >= 16L);
        assertEquals(1, logic.fuelsBurned());
        assertEquals(1, menu.get(10).count());
        assertEquals(1, menu.get(11).count());
    }

    @Test
    void refusesWithoutCoolant() {
        EnergyNode energy = EnergyNode.create(EnergyNodeType.GENERATOR, 512L);
        BlockMenu menu = new BlockMenu(BlockMenuPreset.builder(SlimefunItemId.parse("slimefun:nuclear_reactor"))
                .title("reactor")
                .rows(3)
                .inputSlots(10, 11)
                .outputSlots(14)
                .build());
        menu.set(10, LogicalItemStack.ofSlimefun(SlimefunItemId.parse("slimefun:uranium"), 1));

        ReactorLogic logic = new ReactorLogic(
                "nuclear_reactor",
                energy,
                16L,
                2,
                Set.of("slimefun:uranium"),
                Set.of("slimefun:reactor_collant_cell"),
                Map.of(
                        "slimefun:uranium",
                        SlimefunItemId.parse("slimefun:neptunium"),
                        "slimefun:neptunium",
                        SlimefunItemId.parse("slimefun:plutonium")),
                () -> Optional.of(menu));

        assertEquals(0, logic.tick());
        assertEquals(0L, energy.stored());
        assertEquals(0, logic.fuelsBurned());
    }
}
