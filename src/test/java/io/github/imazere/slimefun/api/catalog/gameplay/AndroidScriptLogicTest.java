package io.github.imazere.slimefun.api.catalog.gameplay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.android.AndroidType;
import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.inventory.BlockMenuPreset;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.inventory.MenuSlotRole;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

class AndroidScriptLogicTest {
    @Test
    void runsDefaultScriptTurningLeft() {
        SlimefunItemId id = SlimefunItemId.parse("slimefun:programmable_android");
        BlockMenu menu = new BlockMenu(BlockMenuPreset.builder(id)
                .title("Android")
                .rows(3)
                .slot(10, MenuSlotRole.INPUT)
                .build());
        menu.set(10, LogicalItemStack.ofSlimefun(SlimefunItemId.parse("slimefun:carbon"), 2));

        AndroidScriptLogic logic =
                new AndroidScriptLogic("programmable_android", AndroidType.NONE, () -> Optional.of(menu));
        logic.setPaused(false);
        logic.setFuel(0);

        assertEquals(AndroidScriptLogic.Facing.NORTH, logic.facing());
        // START (no action) then TURN_LEFT
        assertTrue(logic.tick() > 0);
        assertTrue(logic.tick() > 0);
        assertTrue(logic.actions() >= 1);
        assertEquals(AndroidScriptLogic.Facing.WEST, logic.facing());
    }

    @Test
    void minerDigInstructionIncrementsDigs() {
        SlimefunItemId id = SlimefunItemId.parse("slimefun:programmable_android_miner");
        BlockMenu menu = new BlockMenu(BlockMenuPreset.builder(id)
                .title("Miner")
                .rows(3)
                .slot(10, MenuSlotRole.INPUT)
                .build());
        AndroidScriptLogic logic =
                new AndroidScriptLogic("miner", AndroidType.MINER, () -> Optional.of(menu));
        logic.setScript("START-DIG_FORWARD-REPEAT");
        logic.setPaused(false);
        logic.setFuel(10);

        for (int i = 0; i < 5; i++) {
            logic.tick();
        }
        assertTrue(logic.digs() >= 1);
    }
}
