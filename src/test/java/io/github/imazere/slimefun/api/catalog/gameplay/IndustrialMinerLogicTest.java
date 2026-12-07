package io.github.imazere.slimefun.api.catalog.gameplay;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.android.AndroidWorldActor;
import io.github.imazere.slimefun.api.energy.EnergyNode;
import io.github.imazere.slimefun.api.energy.EnergyNodeType;
import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.inventory.BlockMenuPreset;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.inventory.MenuSlotRole;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.machine.MachineLocation;

class IndustrialMinerLogicTest {
    @Test
    void digsPlaneAndInsertsLoot() {
        EnergyNode energy = EnergyNode.create(EnergyNodeType.CONSUMER, 512L);
        energy.insert(512L);
        BlockMenu menu = new BlockMenu(BlockMenuPreset.builder(SlimefunItemId.parse("slimefun:industrial_miner"))
                .title("miner")
                .rows(3)
                .outputSlots(10, 11, 12)
                .slot(13, MenuSlotRole.DECORATION)
                .build());
        MachineLocation loc = MachineLocation.of("minecraft:overworld", 8, 64, 8);
        List<AndroidWorldActor.Pos> dug = new ArrayList<>();
        AndroidWorldActor actor = new AndroidWorldActor() {
            @Override
            public boolean dig(Pos pos) {
                dug.add(pos);
                return true;
            }

            @Override
            public boolean move(Pos from, Pos to) {
                return false;
            }

            @Override
            public boolean farm(Pos pos) {
                return false;
            }
        };
        IndustrialMinerLogic logic = new IndustrialMinerLogic(
                "industrial_miner",
                energy,
                16L,
                2,
                2,
                () -> Optional.of(menu),
                () -> loc,
                actor,
                () -> LogicalItemStack.ofVanilla("minecraft:cobblestone", 1));

        for (int i = 0; i < 6; i++) {
            logic.tick();
        }
        assertTrue(logic.mined() >= 1);
        assertTrue(!dug.isEmpty());
        assertTrue(menu.get(10).count() >= 1 || menu.get(11).count() >= 1 || menu.get(12).count() >= 1);
    }
}
