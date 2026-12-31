package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

import io.github.imazere.slimefun.api.SlimefunApi;

/** Registers logical armor damage mitigation on the combat registry (NeoForge bridge dispatches). */
public final class ArmorSetBindings {
    private static final Set<SlimefunApi> REGISTERED =
            Collections.newSetFromMap(new IdentityHashMap<>());

    private ArmorSetBindings() {}

    public static void register(SlimefunApi api) {
        synchronized (ArmorSetBindings.class) {
            if (!REGISTERED.add(api)) {
                return;
            }
            ArmorSetSpec.ensureCatalogArmor(api);
            api.combat().onAnyDamage(ArmorSetCombat::mitigate);
        }
    }

    public static boolean isRegistered(SlimefunApi api) {
        synchronized (ArmorSetBindings.class) {
            return REGISTERED.contains(api);
        }
    }
}