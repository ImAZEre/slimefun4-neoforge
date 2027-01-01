package io.github.imazere.slimefun.api.catalog;

import java.util.HashSet;
import java.util.Set;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.energy.EnergyNodeType;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

/** Capacitors / energy storage machines with {@link EnergyNodeType#CAPACITOR} definitions. */
public final class CapacitorEffectProofVerifier {
    private CapacitorEffectProofVerifier() {}

    public static Set<SlimefunItemId> verified(SlimefunApi api) {
        Set<SlimefunItemId> ids = new HashSet<>();
        for (var def : api.machineDefinitions().all()) {
            def.energyType()
                    .filter(type -> type == EnergyNodeType.CAPACITOR)
                    .ifPresent(type -> ids.add(def.id()));
        }
        return ids;
    }
}