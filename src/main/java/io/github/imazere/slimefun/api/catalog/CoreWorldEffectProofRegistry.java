package io.github.imazere.slimefun.api.catalog;

import java.util.HashSet;
import java.util.Set;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.catalog.gameplay.SpecialtyToolBindings;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Effect-proof ids counted toward the frozen <strong>independent strict</strong> gameplay bar.
 *
 * <p>Excludes logical harness verifiers ({@link MachineEffectProofVerifier}, {@link CapacitorEffectProofVerifier},
 * {@link ComponentEffectProofVerifier}, {@link RuneEffectProofVerifier}, bind-only armor/jetpack lists). Only ids
 * verified through placed-world and item-use/combat integration proofs qualify.
 */
public final class CoreWorldEffectProofRegistry {
    private CoreWorldEffectProofRegistry() {}

    public static Set<SlimefunItemId> effectProofIds(SlimefunApi api) {
        Set<SlimefunItemId> ids = new HashSet<>();
        ids.addAll(WorldPlacedMachineEffectProof.verified(api));
        ids.addAll(WorldGadgetEffectProof.verified(api));
        ids.addAll(WorldMultiblockEffectProof.verified(api));
        ids.addAll(WorldToolEffectProof.verified(api));
        ids.addAll(WorldWearableEffectProof.verified(api));
        ids.addAll(WorldArmorCombatProof.verified(api));
        ids.addAll(WorldTalismanEffectProof.verified(api));
        ids.addAll(WorldRuneItemEffectProof.verified(api));
        ids.addAll(WorldPlaceableBlockEffectProof.verified(api));
        return ids;
    }

    /** Test-only: world proof caches are JVM-global; clear before scoring when definitions change. */
    public static void clearCachesForTests() {
        WorldPlacedMachineEffectProof.clearCacheForTests();
        WorldGadgetEffectProof.clearCacheForTests();
        WorldMultiblockEffectProof.clearCacheForTests();
        WorldToolEffectProof.clearCacheForTests();
        WorldWearableEffectProof.clearCacheForTests();
        WorldArmorCombatProof.clearCacheForTests();
        WorldTalismanEffectProof.clearCacheForTests();
        WorldRuneItemEffectProof.clearCacheForTests();
        WorldPlaceableBlockEffectProof.clearCacheForTests();
        SpecialtyToolBindings.clearProofStateForTests();
    }
}