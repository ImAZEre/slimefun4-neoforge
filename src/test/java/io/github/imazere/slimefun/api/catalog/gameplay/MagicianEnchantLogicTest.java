package io.github.imazere.slimefun.api.catalog.gameplay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;

class MagicianEnchantLogicTest {
    @Test
    void pickExtraSkipsExisting() {
        Optional<MagicianEnchantLogic.EnchantPick> pick = MagicianEnchantLogic.pickExtra(
                Set.of("minecraft:sharpness"),
                List.of(
                        new MagicianEnchantLogic.EnchantPick("minecraft:sharpness", 1),
                        new MagicianEnchantLogic.EnchantPick("minecraft:unbreaking", 2)),
                candidate -> true);
        assertTrue(pick.isPresent());
        assertEquals("minecraft:unbreaking", pick.get().enchantId());
    }

    @Test
    void wizardBoostAddsFortuneWithoutSilk() {
        Map<String, Integer> enchants = new LinkedHashMap<>();
        enchants.put("minecraft:efficiency", 3);
        Map<String, Integer> boosted = MagicianEnchantLogic.applyWizardBoost(enchants, true);
        assertTrue(boosted.containsKey("minecraft:fortune"));
        assertTrue(boosted.get("minecraft:fortune") >= 3);
        assertFalse(boosted.containsKey("minecraft:silk_touch"));
    }
}
