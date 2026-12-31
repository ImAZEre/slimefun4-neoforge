package io.github.imazere.slimefun.api.catalog;

import java.util.HashSet;
import java.util.Set;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Effect-proof ids counted toward the frozen <strong>independent strict</strong> gameplay bar.
 *
 * <p>Excludes logical harness verifiers ({@link MachineEffectProofVerifier}, {@link CapacitorEffectProofVerifier},
 * {@link ComponentEffectProofVerifier}, {@link RuneEffectProofVerifier}, bind-only armor/jetpack lists). Only ids
 * verified through {@link WorldPlacedMachineEffectProof} and future world/combat integration tests qualify.
 */
public final class CoreWorldEffectProofRegistry {
    private CoreWorldEffectProofRegistry() {}

    public static Set<SlimefunItemId> effectProofIds(SlimefunApi api) {
        Set<SlimefunItemId> ids = new HashSet<>();
        ids.addAll(WorldPlacedMachineEffectProof.verified(api));
        ids.addAll(WorldGadgetEffectProof.verified(api));
        ids.addAll(WorldMultiblockEffectProof.verified(api));
        ids.addAll(WorldToolEffectProof.verified(api));
        ids.addAll(WorldArmorCombatProof.verified(api));
        ids.addAll(WorldTalismanEffectProof.verified(api));
        ids.addAll(WorldRuneItemEffectProof.verified(api));
        return ids;
    }
}