package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.event.ItemUseContext;
import io.github.imazere.slimefun.api.item.ItemCharge;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

/** Multi-tool mode cycle on item use (NeoForge {@code MultiToolGameEvents} shift-use parity). */
public final class MultiToolBindings {
    private static final Set<SlimefunApi> REGISTERED =
            Collections.newSetFromMap(new IdentityHashMap<>());
    private static final Map<UUID, MultiToolSpec.Mode> MODES = new ConcurrentHashMap<>();

    private MultiToolBindings() {}

    public static void register(SlimefunApi api) {
        synchronized (MultiToolBindings.class) {
            if (!REGISTERED.add(api)) {
                return;
            }
            for (SlimefunItemId id : MultiToolSpec.all().keySet()) {
                api.listeners().onItemUse(id, MultiToolBindings::cycleMode);
            }
        }
    }

    private static boolean cycleMode(ItemUseContext context) {
        SlimefunItemId id = context.itemId();
        if (!MultiToolSpec.isMultiTool(id)) {
            return false;
        }
        float capacity = MultiToolSpec.get(id).orElseThrow().capacity();
        ItemCharge charge = new ItemCharge(capacity, capacity);
        if (!charge.remove(MultiToolSpec.USE_COST)) {
            return false;
        }
        MultiToolSpec.Mode next = MODES.getOrDefault(context.playerId(), MultiToolSpec.Mode.PICKAXE).next();
        MODES.put(context.playerId(), next);
        return true;
    }

    public static MultiToolSpec.Mode mode(UUID playerId) {
        return MODES.getOrDefault(playerId, MultiToolSpec.Mode.PICKAXE);
    }

    public static void clearProofStateForTests() {
        MODES.clear();
    }
}