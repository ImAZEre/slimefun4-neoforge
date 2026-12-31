package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import io.github.imazere.slimefun.api.SlimefunApi;
import net.minecraft.core.BlockPos;

import io.github.imazere.slimefun.api.event.BlockBreakContext;
import io.github.imazere.slimefun.api.event.ItemUseContext;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.world.StaticWorldEnvironmentView;

/** Item-use / block-break handlers backed by per-player {@link StaticWorldEnvironmentView}. */
public final class ToolWorldBindings {
    private static final Set<SlimefunApi> REGISTERED =
            Collections.newSetFromMap(new IdentityHashMap<>());
    private static final Map<UUID, StaticWorldEnvironmentView> playerWorlds = new ConcurrentHashMap<>();

    private ToolWorldBindings() {}

    public static Map<UUID, StaticWorldEnvironmentView> playerWorlds() {
        return playerWorlds;
    }

    public static void register(SlimefunApi api) {
        Objects.requireNonNull(api, "api");
        synchronized (ToolWorldBindings.class) {
            if (!REGISTERED.add(api)) {
                return;
            }
            GeoScanBindings.register(api);
            GpsPortableBindings.register(api);
            MultiToolBindings.register(api);
            BackpackUseBindings.register(api);
            BarterDropBindings.register(api);
            CombatToolBindings.register(api);
            registerPan(api, "gold_pan", "minecraft:gravel");
            registerPan(api, "nether_gold_pan", "minecraft:soul_sand");
            registerExplosive(api, "explosive_pickaxe", true);
            registerExplosive(api, "explosive_shovel", false);
            registerVeinOrSeismic(api, "pickaxe_of_vein_mining", true);
            registerVeinOrSeismic(api, "seismic_axe", false);
            registerCropItemUse(api, "infernal_bonemeal");
            registerPortableDiscard(api, "portable_dustbin");
        }
    }

    private static void registerVeinOrSeismic(SlimefunApi api, String path, boolean vein) {
        SlimefunItemId id = SlimefunItemId.parse("slimefun:" + path);
        api.listeners().onToolBreak(id, ctx -> vein ? veinBreak(ctx) : seismicBreak(ctx));
    }

    private static void registerPan(SlimefunApi api, String path, String targetBlock) {
        SlimefunItemId id = SlimefunItemId.parse("slimefun:" + path);
        api.listeners().onItemUse(id, ctx -> panUse(ctx, targetBlock));
    }

    private static void registerExplosive(SlimefunApi api, String path, boolean pick) {
        SlimefunItemId id = SlimefunItemId.parse("slimefun:" + path);
        api.listeners().onToolBreak(id, ctx -> explosiveBreak(ctx, pick));
    }

    private static void registerCropItemUse(SlimefunApi api, String path) {
        SlimefunItemId id = SlimefunItemId.parse("slimefun:" + path);
        api.listeners().onItemUse(id, ToolWorldBindings::cropAgingUse);
    }

    private static void registerPortableDiscard(SlimefunApi api, String path) {
        SlimefunItemId id = SlimefunItemId.parse("slimefun:" + path);
        api.listeners().onItemUse(id, ctx -> true);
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

    private static boolean cropAgingUse(ItemUseContext context) {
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
        var current = world.blockIdAt(x, y, z);
        if (current.isEmpty()) {
            return false;
        }
        return OrganicFertilizerLogic.ageCropBlockId(current.get())
                .map(aged -> {
                    world.setBlockIdAt(x, y, z, aged);
                    return true;
                })
                .orElse(false);
    }

    private static boolean explosiveBreak(BlockBreakContext context, boolean pick) {
        StaticWorldEnvironmentView world = playerWorlds.get(context.playerId());
        if (world == null) {
            return true;
        }
        int ox = context.x();
        int oy = context.y();
        int oz = context.z();
        int broken = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = pick ? -1 : 0; dy <= (pick ? 1 : 0); dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) {
                        continue;
                    }
                    int x = ox + dx;
                    int y = oy + dy;
                    int z = oz + dz;
                    var block = world.blockIdAt(x, y, z);
                    if (block.isPresent() && !block.get().equals("minecraft:air")) {
                        world.setBlockIdAt(x, y, z, "minecraft:air");
                        broken++;
                    }
                }
            }
        }
        return broken > 0;
    }

    private static boolean veinBreak(BlockBreakContext context) {
        StaticWorldEnvironmentView world = playerWorlds.get(context.playerId());
        if (world == null) {
            return true;
        }
        int ox = context.x();
        int oy = context.y();
        int oz = context.z();
        String target = world.blockIdAt(ox, oy, oz).orElse("minecraft:stone");
        var vein = VeinMiningLogic.collectVein(
                new BlockPos(ox, oy, oz),
                pos -> world.blockIdAt(pos.getX(), pos.getY(), pos.getZ()).orElse("").equals(target),
                24,
                8);
        int broken = 0;
        for (BlockPos pos : vein) {
            if (pos.getX() == ox && pos.getY() == oy && pos.getZ() == oz) {
                continue;
            }
            if (world.blockIdAt(pos.getX(), pos.getY(), pos.getZ()).isPresent()) {
                world.setBlockIdAt(pos.getX(), pos.getY(), pos.getZ(), "minecraft:air");
                broken++;
            }
        }
        return broken > 0;
    }

    private static boolean seismicBreak(BlockBreakContext context) {
        return explosiveBreak(context, true);
    }
}