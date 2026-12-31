package io.github.imazere.slimefun.api.catalog;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.catalog.gameplay.ArmorSetBindings;
import io.github.imazere.slimefun.api.catalog.gameplay.ArmorSetSpec;
import io.github.imazere.slimefun.api.combat.DamageContext;
import io.github.imazere.slimefun.api.combat.DamageType;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

/** Verifies worn armor mitigation through {@link io.github.imazere.slimefun.api.combat.CombatRegistry#dispatchDamage}. */
public final class WorldArmorCombatProof {
    private static volatile Set<SlimefunItemId> cached;

    private WorldArmorCombatProof() {}

    public static Set<SlimefunItemId> verified(SlimefunApi api) {
        Set<SlimefunItemId> hit = cached;
        if (hit != null) {
            return hit;
        }
        synchronized (WorldArmorCombatProof.class) {
            if (cached != null) {
                return cached;
            }
            ArmorSetBindings.register(api);
            Set<SlimefunItemId> ids = new HashSet<>();
            UUID target = UUID.fromString("00000000-0000-0000-0000-000000000055");
            for (SlimefunItemId armorId : ArmorSetSpec.effectProofIds(api)) {
                DamageContext context =
                        new DamageContext(null, target, null, null, DamageType.MELEE, 20f);
                context.addWornArmor(armorId);
                float before = context.amount();
                api.combat().dispatchDamage(context);
                if (!context.isCanceled() && context.amount() < before) {
                    ids.add(armorId);
                }
            }
            cached = Set.copyOf(ids);
            return cached;
        }
    }

    static void clearCacheForTests() {
        cached = null;
    }
}