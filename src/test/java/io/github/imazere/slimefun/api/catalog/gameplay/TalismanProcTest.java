package io.github.imazere.slimefun.api.catalog.gameplay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.item.SlimefunItemId;

class TalismanProcTest {
    @Test
    void minerProcsOnBlockBreak() {
        Optional<TalismanProc.Activation> activation = TalismanProc.tryActivate(
                TalismanSpec.Trigger.BLOCK_BREAK,
                List.of(SlimefunItemId.parse("slimefun:miner_talisman")),
                bound -> 0);
        assertTrue(activation.isPresent());
        assertFalse(activation.get().consumable());
        assertEquals(
                SlimefunItemId.parse("slimefun:miner_talisman"), activation.get().talismanId());
    }

    @Test
    void warriorHasStrengthEffect() {
        TalismanSpec warrior =
                TalismanSpec.get(SlimefunItemId.parse("slimefun:warrior_talisman")).orElseThrow();
        assertEquals(1, warrior.effects().size());
        assertEquals("minecraft:strength", warrior.effects().getFirst().effectId());
    }
}
