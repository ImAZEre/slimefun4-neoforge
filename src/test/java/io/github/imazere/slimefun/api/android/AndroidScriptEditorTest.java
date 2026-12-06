package io.github.imazere.slimefun.api.android;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.catalog.gameplay.AndroidScriptLogic;
import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.inventory.BlockMenuPreset;
import io.github.imazere.slimefun.api.inventory.MenuSlotRole;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

class AndroidScriptEditorTest {
    @Test
    void buildsAndAppliesScriptWithWorldDig() {
        AndroidScriptEditor editor = new AndroidScriptEditor();
        assertTrue(editor.append(AndroidInstruction.DIG_FORWARD));
        AndroidScript script = editor.build();
        assertEquals("START-DIG_FORWARD-REPEAT", script.source());

        AtomicInteger digs = new AtomicInteger();
        AndroidWorldActor actor = new AndroidWorldActor() {
            @Override
            public boolean dig(Pos pos) {
                digs.incrementAndGet();
                return true;
            }

            @Override
            public boolean move(Pos from, Pos to) {
                return true;
            }

            @Override
            public boolean farm(Pos pos) {
                return false;
            }
        };

        SlimefunItemId id = SlimefunItemId.parse("slimefun:programmable_android_miner");
        BlockMenu menu = new BlockMenu(BlockMenuPreset.builder(id)
                .title("Miner")
                .rows(3)
                .slot(10, MenuSlotRole.INPUT)
                .build());
        AndroidScriptLogic logic =
                new AndroidScriptLogic("miner", AndroidType.MINER, () -> java.util.Optional.of(menu), actor, 0, 64, 0);
        logic.applyEditor(editor);
        logic.setPaused(false);
        logic.setFuel(10);
        for (int i = 0; i < 4; i++) {
            logic.tick();
        }
        assertTrue(logic.digs() >= 1);
        assertTrue(digs.get() >= 1);
        assertTrue(logic.worldDigHits() >= 1);
    }
}
