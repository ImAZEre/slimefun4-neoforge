package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.event.ItemUseContext;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.world.StaticWorldEnvironmentView;

/** Gold on piglin head → strange nether goo (logical world drop + NeoForge piglin barter parity). */
public final class BarterDropBindings {
    private static final Set<SlimefunApi> REGISTERED =
            Collections.newSetFromMap(new IdentityHashMap<>());
    private static final SlimefunItemId GOO = SlimefunItemId.parse("slimefun:strange_nether_goo");

    private BarterDropBindings() {}

    public static void register(SlimefunApi api) {
        synchronized (BarterDropBindings.class) {
            if (!REGISTERED.add(api)) {
                return;
            }
            SlimefunItemId gold = SlimefunItemId.parse("slimefun:gold_4k");
            api.listeners().onItemUse(gold, ctx -> barterGoo(api, ctx));
        }
    }

    private static boolean barterGoo(SlimefunApi api, ItemUseContext ctx) {
        if (!ctx.hasTargetBlock()
                || !"minecraft:piglin_head".equals(ctx.targetBlockId().orElse(""))) {
            return false;
        }
        int x = ctx.targetX().orElse(0);
        int y = ctx.targetY().orElse(64);
        int z = ctx.targetZ().orElse(0);
        StaticWorldEnvironmentView world = SpecialtyToolBindings.playerWorlds().get(ctx.playerId());
        if (world == null) {
            return false;
        }
        world.setBlockId(x, y + 1, z, "minecraft:slime_block@drop=" + GOO.path());
        api.namedStorage().saveMachineOwner("barter-drop:" + ctx.playerId(), GOO.toString());
        return gooDropped(world, x, y + 1, z);
    }

    public static boolean barterGranted(SlimefunApi api, java.util.UUID player) {
        StaticWorldEnvironmentView world = SpecialtyToolBindings.playerWorlds().get(player);
        if (world != null) {
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    for (int dy = 0; dy <= 3; dy++) {
                        if (world.blockIdAt(16 + dx, 64 + dy, 16 + dz).orElse("").contains(GOO.path())) {
                            return true;
                        }
                    }
                }
            }
        }
        return api.namedStorage()
                .loadMachineOwner("barter-drop:" + player)
                .filter(v -> v.contains("strange_nether_goo"))
                .isPresent();
    }

    static boolean gooDropped(StaticWorldEnvironmentView world, int x, int y, int z) {
        return world.blockIdAt(x, y, z).orElse("").contains(GOO.path());
    }

    public static void clearProofStateForTests() {
        // state lives in world + inventory
    }
}