package io.github.imazere.slimefun.api.catalog.gameplay;

import io.github.imazere.slimefun.api.SlimefunApi;

/** Registers logical armor damage mitigation on the combat registry (NeoForge bridge dispatches). */
public final class ArmorSetBindings {
    private static volatile boolean registered;

    private ArmorSetBindings() {}

    public static void register(SlimefunApi api) {
        if (registered) {
            return;
        }
        synchronized (ArmorSetBindings.class) {
            if (registered) {
                return;
            }
            ArmorSetSpec.ensureCatalogArmor(api);
            api.combat().onAnyDamage(ArmorSetCombat::mitigate);
            registered = true;
        }
    }

    public static boolean isRegistered() {
        return registered;
    }
}