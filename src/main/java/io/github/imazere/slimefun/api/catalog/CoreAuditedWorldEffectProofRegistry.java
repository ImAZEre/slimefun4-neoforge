package io.github.imazere.slimefun.api.catalog;

import java.util.HashSet;
import java.util.Set;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Audited placed-world / item-use effect proof ids (third independent strict confirm bar).
 *
 * <p>Excludes harness verifiers, ingredient/recipe closure, stub {@code ctx -> true} listeners,
 * logical-only wearable/armor/talisman proof classes, capacitors/battery, and barter stubs.
 */
public final class CoreAuditedWorldEffectProofRegistry {
    private CoreAuditedWorldEffectProofRegistry() {}

    public static Set<SlimefunItemId> effectProofIds(SlimefunApi api) {
        Set<SlimefunItemId> ids = new HashSet<>();
        ids.addAll(WorldPlacedMachineEffectProof.verified(api));
        ids.addAll(WorldMultiblockEffectProof.verifiedStructureIds(api));
        ids.addAll(WorldGadgetEffectProof.verifiedCropEffects(api));
        ids.addAll(WorldToolEffectProof.verified(api));
        ids.addAll(WorldPlaceableBlockEffectProof.verifiedElevatorOnly(api));
        return ids;
    }

    public static void clearCachesForTests() {
        WorldPlacedMachineEffectProof.clearCacheForTests();
        WorldMultiblockEffectProof.clearCacheForTests();
        WorldGadgetEffectProof.clearCacheForTests();
        WorldToolEffectProof.clearCacheForTests();
        WorldPlaceableBlockEffectProof.clearCacheForTests();
        WorldRuneItemEffectProof.clearCacheForTests();
        io.github.imazere.slimefun.api.catalog.gameplay.SpecialtyToolBindings.clearProofStateForTests();
        io.github.imazere.slimefun.api.catalog.gameplay.WearableGameplayBindings.clearProofStateForTests();
        io.github.imazere.slimefun.api.catalog.gameplay.BackpackUseBindings.clearProofStateForTests();
        io.github.imazere.slimefun.api.catalog.gameplay.RuneItemEffects.clearBuffsForTests();
    }
}