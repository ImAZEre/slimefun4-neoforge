package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.event.ItemUseContext;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.world.StaticWorldEnvironmentView;

/** Item-use handlers backed by per-player {@link StaticWorldEnvironmentView} (gold pan, etc.). */
public final class ToolWorldBindings {
    private static final Map<UUID, StaticWorldEnvironmentView> playerWorlds = new ConcurrentHashMap<>();

    private ToolWorldBindings() {}

    public static Map<UUID, StaticWorldEnvironmentView> playerWorlds() {
        return playerWorlds;
    }

    public static void register(SlimefunApi api) {
        Objects.requireNonNull(api, "api");
        registerPan(api, "gold_pan", "minecraft:gravel");
        registerPan(api, "nether_gold_pan", "minecraft:soul_sand");
    }

    private static void registerPan(SlimefunApi api, String path, String targetBlock) {
        SlimefunItemId id = SlimefunItemId.parse("slimefun:" + path);
        api.listeners().onItemUse(id, ctx -> panUse(ctx, targetBlock));
    }

    private static boolean panUse(ItemUseContext context, String targetBlock) {
        if (!context.hasTargetBlock()) {
            return false;
        }
        StaticWorldEnvironmentView world = playerWorlds.get(context.playerId());
        if (world == null) {
            return false;
        }
        int x = context.targetX().orElseThrow();
        int y = context.targetY().orElseThrow();
        int z = context.targetZ().orElseThrow();
        var block = world.blockIdAt(x, y, z);
        if (block.isEmpty() || !targetBlock.equals(block.get())) {
            return false;
        }
        world.setBlockIdAt(x, y, z, "minecraft:air");
        return true;
    }
}