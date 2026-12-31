package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.event.ItemUseContext;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

/** Logical piglin barter (gold on piglin head → strange nether goo). */
public final class BarterDropBindings {
    private static final Set<SlimefunApi> REGISTERED =
            Collections.newSetFromMap(new IdentityHashMap<>());

    private BarterDropBindings() {}

    public static void register(SlimefunApi api) {
        synchronized (BarterDropBindings.class) {
            if (!REGISTERED.add(api)) {
                return;
            }
            SlimefunItemId gold = SlimefunItemId.parse("slimefun:gold_4k");
            api.listeners()
                    .onItemUse(
                            gold,
                            ctx -> {
                                if (!ctx.hasTargetBlock()
                                        || !"minecraft:piglin_head"
                                                .equals(ctx.targetBlockId().orElse(""))) {
                                    return false;
                                }
                                api.namedStorage()
                                        .saveMachineOwner(
                                                "barter:" + ctx.playerId(),
                                                SlimefunItemId.parse("slimefun:strange_nether_goo")
                                                        .toString());
                                return true;
                            });
        }
    }

    public static boolean barterGranted(SlimefunApi api, java.util.UUID player) {
        return api.namedStorage()
                .loadMachineOwner("barter:" + player)
                .filter(
                        v ->
                                v.contains("strange_nether_goo")
                                        || v.equals(
                                                SlimefunItemId.parse("slimefun:strange_nether_goo")
                                                        .toString()))
                .isPresent();
    }
}