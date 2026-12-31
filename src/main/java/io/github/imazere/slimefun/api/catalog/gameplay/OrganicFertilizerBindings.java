package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.event.ItemUseContext;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.world.StaticWorldEnvironmentView;

/** Registers item-use handlers that mutate {@link #playerWorlds()} crops (survival effect path). */
public final class OrganicFertilizerBindings {
    private static final Map<UUID, StaticWorldEnvironmentView> playerWorlds = new ConcurrentHashMap<>();

    private OrganicFertilizerBindings() {}

    public static Map<UUID, StaticWorldEnvironmentView> playerWorlds() {
        return playerWorlds;
    }

    public static void register(SlimefunApi api) {
        Objects.requireNonNull(api, "api");
        for (String path : OrganicFertilizerLogic.FERTILIZER_PATHS) {
            registerCropUse(api, path);
        }
        for (String path : OrganicFertilizerLogic.ORGANIC_FOOD_PATHS) {
            registerCropUse(api, path);
        }
    }

    private static void registerCropUse(SlimefunApi api, String path) {
        SlimefunItemId id = SlimefunItemId.parse("slimefun:" + path);
        api.listeners().onItemUse(id, OrganicFertilizerBindings::onFertilizerUse);
    }

    private static boolean onFertilizerUse(ItemUseContext context) {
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
        Optional<String> current = world.blockIdAt(x, y, z);
        if (current.isEmpty()) {
            return false;
        }
        Optional<String> aged = OrganicFertilizerLogic.ageCropBlockId(current.get());
        if (aged.isEmpty()) {
            return false;
        }
        world.setBlockIdAt(x, y, z, aged.get());
        return true;
    }
}