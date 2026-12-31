package io.github.imazere.slimefun.api.catalog;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import io.github.imazere.slimefun.api.item.SlimefunItemId;

/** Core placeable blocks bound in {@code CoreGameplayBindings} (structure / gadget blocks). */
public final class PlaceableBlockEffectProofVerifier {
    private static final List<String> PLACEABLE = List.of(
            "wither_proof_glass",
            "wither_proof_obsidian",
            "elevator_plate",
            "broken_spawner",
            "reinforced_spawner",
            "ancient_pedestal",
            "gold_24k_block",
            "hardened_glass",
            "magical_glass");

    private PlaceableBlockEffectProofVerifier() {}

    public static Set<SlimefunItemId> verified() {
        Set<SlimefunItemId> ids = new HashSet<>();
        for (String path : PLACEABLE) {
            ids.add(SlimefunItemId.parse("slimefun:" + path));
        }
        return ids;
    }
}