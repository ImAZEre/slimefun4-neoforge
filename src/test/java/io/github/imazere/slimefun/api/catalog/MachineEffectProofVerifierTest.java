package io.github.imazere.slimefun.api.catalog;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

class MachineEffectProofVerifierTest {
    @Test
    void verifiesCoreProcessingMachines() {
        SlimefunApi api = SlimefunApi.createDefault();
        var verified = MachineEffectProofVerifier.verified(api);
        assertTrue(verified.contains(SlimefunItemId.parse("slimefun:freezer")));
        assertTrue(verified.contains(SlimefunItemId.parse("slimefun:carbon_press")));
        assertTrue(verified.contains(SlimefunItemId.parse("slimefun:auto_anvil")));
        assertTrue(verified.contains(SlimefunItemId.parse("slimefun:iron_golem_assembler")));
        assertTrue(verified.contains(SlimefunItemId.parse("slimefun:wither_assembler")));
    }
}