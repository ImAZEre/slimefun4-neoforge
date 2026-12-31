package io.github.imazere.slimefun.api.catalog;

import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.catalog.gameplay.ArmorSetSpec;

class WorldArmorCombatProofTest {
    @Test
    void armorMitigationCreditsPieces() {
        WorldArmorCombatProof.clearCacheForTests();
        SlimefunApi api = SlimefunApi.createDefault();
        assertFalse(ArmorSetSpec.effectProofIds(api).isEmpty(), "catalog armor scan");
        assertFalse(WorldArmorCombatProof.verified(api).isEmpty(), "combat dispatch mitigation");
    }
}