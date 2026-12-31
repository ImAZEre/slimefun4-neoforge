package io.github.imazere.slimefun.api.catalog;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.catalog.gameplay.ToolWorldBindings;
import io.github.imazere.slimefun.api.event.ItemUseContext;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.world.StaticWorldEnvironmentView;

public final class WorldToolEffectProof {
    private static final UUID PROOF_PLAYER = UUID.fromString("00000000-0000-0000-0000-000000000077");
    private static volatile Set<SlimefunItemId> cached;

    private WorldToolEffectProof() {}

    public static Set<SlimefunItemId> verified(SlimefunApi api) {
        Set<SlimefunItemId> hit = cached;
        if (hit != null) {
            return hit;
        }
        synchronized (WorldToolEffectProof.class) {
            if (cached != null) {
                return cached;
            }
            ToolWorldBindings.register(api);
            Set<SlimefunItemId> ids = new HashSet<>();
            verifyPan(api, ids, "gold_pan", "minecraft:gravel");
            verifyPan(api, ids, "nether_gold_pan", "minecraft:soul_sand");
            cached = Set.copyOf(ids);
            return cached;
        }
    }

    private static void verifyPan(
            SlimefunApi api, Set<SlimefunItemId> ids, String path, String blockId) {
        StaticWorldEnvironmentView world = new StaticWorldEnvironmentView("minecraft:overworld");
        world.setBlockId(4, 64, 4, blockId);
        ToolWorldBindings.playerWorlds().put(PROOF_PLAYER, world);
        try {
            SlimefunItemId id = SlimefunItemId.parse("slimefun:" + path);
            ItemUseContext ctx =
                    new ItemUseContext(id, PROOF_PLAYER, "proof", true, 4, 64, 4, blockId);
            if (api.listeners().dispatchItemUse(ctx)) {
                if (world.blockIdAt(4, 64, 4).orElse("").equals("minecraft:air")) {
                    ids.add(id);
                }
            }
        } finally {
            ToolWorldBindings.playerWorlds().remove(PROOF_PLAYER);
        }
    }

    static void clearCacheForTests() {
        cached = null;
    }
}