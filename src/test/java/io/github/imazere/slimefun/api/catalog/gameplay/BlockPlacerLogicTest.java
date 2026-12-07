package io.github.imazere.slimefun.api.catalog.gameplay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.energy.EnergyNode;
import io.github.imazere.slimefun.api.energy.EnergyNodeType;
import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.inventory.BlockMenuPreset;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.machine.MachineLocation;

class BlockPlacerLogicTest {
    @Test
    void placesFromInputAndConsumesStack() {
        EnergyNode energy = EnergyNode.create(EnergyNodeType.CONSUMER, 128L);
        energy.insert(128L);
        BlockMenu menu = new BlockMenu(BlockMenuPreset.builder(SlimefunItemId.parse("slimefun:block_placer"))
                .title("placer")
                .rows(3)
                .inputSlots(10, 11)
                .outputSlots(14)
                .build());
        menu.set(10, LogicalItemStack.ofVanilla("minecraft:cobblestone", 3));
        MachineLocation loc = MachineLocation.of("minecraft:overworld", 1, 64, 1);
        List<LogicalItemStack> placedStacks = new ArrayList<>();
        AtomicBoolean accept = new AtomicBoolean(true);
        BlockPlacerLogic logic = new BlockPlacerLogic(
                "block_placer",
                energy,
                8L,
                2,
                () -> Optional.of(menu),
                () -> loc,
                (origin, stack) -> {
                    if (!accept.get()) {
                        return false;
                    }
                    placedStacks.add(stack);
                    return true;
                });

        for (int i = 0; i < 2; i++) {
            logic.tick();
        }
        assertTrue(logic.placed() >= 1);
        assertEquals(2, menu.get(10).count());
        assertEquals(1, placedStacks.size());
    }
}
