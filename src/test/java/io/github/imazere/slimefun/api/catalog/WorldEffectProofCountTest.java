package io.github.imazere.slimefun.api.catalog;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.SlimefunApi;

/** Logs world effect proof sizes for auditing independent_strict progress. */
class WorldEffectProofCountTest {
    @Test
    void logWorldProofSizes() {
        SlimefunApi api = SlimefunApi.createDefault();
        WorldPlacedMachineEffectProof.clearCacheForTests();
        WorldGadgetEffectProof.clearCacheForTests();
        WorldMultiblockEffectProof.clearCacheForTests();
        WorldArmorCombatProof.clearCacheForTests();
        WorldTalismanEffectProof.clearCacheForTests();
        WorldRuneItemEffectProof.clearCacheForTests();
        WorldToolEffectProof.clearCacheForTests();
        WorldWearableEffectProof.clearCacheForTests();
        int placed = WorldPlacedMachineEffectProof.verified(api).size();
        int gadgets = WorldGadgetEffectProof.verified(api).size();
        int world = CoreWorldEffectProofRegistry.effectProofIds(api).size();
        System.out.printf(
                "WORLD_EFFECT_PROOF placed_machines=%d gadgets=%d registry_total=%d%n", placed, gadgets, world);
    }
}