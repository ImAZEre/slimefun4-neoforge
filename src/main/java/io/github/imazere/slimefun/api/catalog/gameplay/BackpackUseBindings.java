package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.event.ItemUseContext;
import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

/** Opens backpack storage on item use (NeoForge {@code BackpackGameEvents} parity). */
public final class BackpackUseBindings {
    private static final Set<SlimefunApi> REGISTERED =
            Collections.newSetFromMap(new IdentityHashMap<>());
    private static final Map<UUID, UUID> INSTANCE_IDS = new ConcurrentHashMap<>();

    private BackpackUseBindings() {}

    public static void register(SlimefunApi api) {
        synchronized (BackpackUseBindings.class) {
            if (!REGISTERED.add(api)) {
                return;
            }
            for (BackpackSpec spec : BackpackSpec.all().values()) {
                registerBackpack(api, spec.id());
            }
            registerBackpack(api, SlimefunItemId.parse("slimefun:ender_backpack"));
        }
    }

    private static void registerBackpack(SlimefunApi api, SlimefunItemId id) {
        api.listeners().onItemUse(id, ctx -> openBackpack(api, ctx));
    }

    private static boolean openBackpack(SlimefunApi api, ItemUseContext context) {
        SlimefunItemId id = context.itemId();
        if (!BackpackSpec.isBackpack(id) && !"ender_backpack".equals(id.path())) {
            return false;
        }
        UUID instanceId = INSTANCE_IDS.computeIfAbsent(
                context.playerId(), ignored -> UUID.fromString("00000000-0000-4000-8000-0000000000a1"));
        BlockMenu menu = api.backpacks().openOrCreate(instanceId, id);
        if (menu.size() > 0 && menu.get(0).isEmpty()) {
            menu.set(0, LogicalItemStack.ofVanilla("minecraft:stone", 1));
        }
        api.namedStorage()
                .saveMachineOwner(
                        "backpack-open:" + context.playerId(), "minecraft:overworld@player_storage");
        return menu.size() > 0 && !menu.get(0).isEmpty();
    }

    public static void clearProofStateForTests() {
        INSTANCE_IDS.clear();
    }
}