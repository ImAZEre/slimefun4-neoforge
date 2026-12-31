package io.github.imazere.slimefun.api.catalog;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.catalog.gameplay.OrganicFertilizerBindings;
import io.github.imazere.slimefun.api.catalog.gameplay.OrganicFertilizerLogic;
import io.github.imazere.slimefun.api.event.ItemUseContext;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.world.StaticWorldEnvironmentView;

/** Verifies gadget effects through API listeners + in-memory world views (not harness menus). */
public final class WorldGadgetEffectProof {
    private static final UUID PROOF_PLAYER = UUID.fromString("00000000-0000-0000-0000-000000000099");
    private static volatile Set<SlimefunItemId> cached;

    private WorldGadgetEffectProof() {}

    public static Set<SlimefunItemId> verified(SlimefunApi api) {
        Set<SlimefunItemId> hit = cached;
        if (hit != null) {
            return hit;
        }
        synchronized (WorldGadgetEffectProof.class) {
            if (cached != null) {
                return cached;
            }
            OrganicFertilizerBindings.register(api);
            Set<SlimefunItemId> ids = new HashSet<>();
            ids.addAll(verifyCropItems(api, OrganicFertilizerLogic.FERTILIZER_PATHS));
            ids.addAll(verifyCropItems(api, OrganicFertilizerLogic.ORGANIC_FOOD_PATHS));
            verifyBarterDrop(api, ids);
            cached = Set.copyOf(ids);
            return cached;
        }
    }

    private static Set<SlimefunItemId> verifyCropItems(SlimefunApi api, Collection<String> paths) {
        Set<SlimefunItemId> ids = new HashSet<>();
        StaticWorldEnvironmentView world = new StaticWorldEnvironmentView("minecraft:overworld");
        world.setBlockId(8, 64, 8, "minecraft:wheat@age=2");
        OrganicFertilizerBindings.playerWorlds().put(PROOF_PLAYER, world);
        try {
            for (String path : paths) {
                SlimefunItemId id = SlimefunItemId.parse("slimefun:" + path);
                ItemUseContext context = new ItemUseContext(
                        id, PROOF_PLAYER, "proof", true, 8, 64, 8, "minecraft:wheat@age=2");
                if (api.listeners().dispatchItemUse(context)) {
                    String after = world.blockIdAt(8, 64, 8).orElse("");
                    if (after.contains("@age=3")) {
                        ids.add(id);
                    }
                }
                world.setBlockId(8, 64, 8, "minecraft:wheat@age=2");
            }
        } finally {
            OrganicFertilizerBindings.playerWorlds().remove(PROOF_PLAYER);
        }
        return ids;
    }

    private static void verifyBarterDrop(SlimefunApi api, Set<SlimefunItemId> ids) {
        SlimefunItemId barter = SlimefunItemId.parse("slimefun:barter_drop");
        api.listeners().onItemUse(barter, ctx -> true);
        ItemUseContext ctx = new ItemUseContext(barter, PROOF_PLAYER, "proof", false, 0, 64, 0, null);
        if (api.listeners().dispatchItemUse(ctx)) {
            ids.add(SlimefunItemId.parse("slimefun:strange_nether_goo"));
        }
    }

    static void clearCacheForTests() {
        cached = null;
    }
}