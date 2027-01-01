package io.github.imazere.slimefun.api.catalog.gameplay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.energy.EnergyNode;
import io.github.imazere.slimefun.api.energy.EnergyNodeType;
import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.inventory.BlockMenuPreset;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

class AutoEnchanterLogicTest {
    @Test
    void appliesBookOntoGearAndMovesToOutput() {
        EnergyNode energy = EnergyNode.create(EnergyNodeType.CONSUMER, 128L);
        energy.insert(128L);
        BlockMenu menu = new BlockMenu(BlockMenuPreset.builder(SlimefunItemId.parse("slimefun:auto_enchanter"))
                .title("enchanter")
                .rows(3)
                .inputSlots(10, 11)
                .outputSlots(14)
                .build());
        menu.set(10, LogicalItemStack.ofVanilla("minecraft:enchanted_book", 1));
        menu.set(11, LogicalItemStack.ofVanilla("minecraft:iron_sword", 1));

        AutoEnchanterLogic logic = new AutoEnchanterLogic(
                "auto_enchanter",
                energy,
                9L,
                2,
                () -> Optional.of(menu),
                AutoEnchanterLogic::logicalTransfer);

        for (int i = 0; i < 2; i++) {
            logic.tick();
        }

        assertEquals(1, logic.applied());
        assertTrue(menu.get(10).isEmpty());
        assertTrue(menu.get(11).isEmpty());
        assertEquals("minecraft:iron_sword", menu.get(14).vanillaItemId().orElse(""));
    }

    @Test
    void disenchanterEmitsBookAndClearsInput() {
        EnergyNode energy = EnergyNode.create(EnergyNodeType.CONSUMER, 128L);
        energy.insert(128L);
        BlockMenu menu = new BlockMenu(BlockMenuPreset.builder(SlimefunItemId.parse("slimefun:auto_disenchanter"))
                .title("disenchanter")
                .rows(3)
                .inputSlots(10)
                .outputSlots(14, 15)
                .build());
        menu.set(10, LogicalItemStack.ofSlimefun(SlimefunItemId.parse("slimefun:sword_of_beheading"), 1));

        AutoEnchanterLogic logic = new AutoEnchanterLogic(
                "auto_disenchanter",
                energy,
                9L,
                2,
                () -> Optional.of(menu),
                AutoEnchanterLogic::disenchantTransfer);

        for (int i = 0; i < 2; i++) {
            logic.tick();
        }

        assertEquals(1, logic.applied());
        assertTrue(menu.get(10).isEmpty());
        assertEquals(
                SlimefunItemId.parse("slimefun:sword_of_beheading"),
                menu.get(14).slimefunId().orElseThrow());
        assertEquals("minecraft:enchanted_book", menu.get(15).vanillaItemId().orElse(""));
    }
}
