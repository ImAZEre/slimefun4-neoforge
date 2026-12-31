package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.event.BlockInteractContext;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.world.StaticWorldEnvironmentView;

/** Block interact listeners for placeable Slimefun blocks (elevator, spawners, wither-proof). */
public final class PlaceableBlockBindings {
    private static final Set<SlimefunApi> REGISTERED =
            Collections.newSetFromMap(new IdentityHashMap<>());
    private static final Map<UUID, StaticWorldEnvironmentView> columnWorlds = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> elevatorTeleports = new ConcurrentHashMap<>();

    private PlaceableBlockBindings() {}

    public static Map<UUID, StaticWorldEnvironmentView> columnWorlds() {
        return columnWorlds;
    }

    public static boolean elevatorMoved(UUID player) {
        return elevatorTeleports.remove(player) != null;
    }

    public static void register(SlimefunApi api) {
        synchronized (PlaceableBlockBindings.class) {
            if (!REGISTERED.add(api)) {
                return;
            }
            registerElevator(api);
            registerSpawner(api, "broken_spawner");
            registerSpawner(api, "reinforced_spawner");
            registerWitherProof(api, "wither_proof_glass");
            registerWitherProof(api, "wither_proof_obsidian");
            registerWitherProof(api, "hardened_glass");
        }
    }

    private static void registerElevator(SlimefunApi api) {
        SlimefunItemId id = SlimefunItemId.parse("slimefun:elevator_plate");
        api.listeners().onBlockInteract(id, PlaceableBlockBindings::elevatorInteract);
    }

    private static void registerSpawner(SlimefunApi api, String path) {
        SlimefunItemId id = SlimefunItemId.parse("slimefun:" + path);
        api.listeners().onBlockInteract(id, ctx -> {
            api.namedStorage().saveMachineOwner(locationKey(ctx), "spawner-proof");
            return true;
        });
    }

    private static void registerWitherProof(SlimefunApi api, String path) {
        SlimefunItemId id = SlimefunItemId.parse("slimefun:" + path);
        api.listeners()
                .onBlockInteract(
                        id,
                        ctx -> {
                            StaticWorldEnvironmentView world = columnWorlds.get(ctx.playerId());
                            if (world != null) {
                                world.setBlockId(
                                        ctx.x(),
                                        ctx.y(),
                                        ctx.z(),
                                        "slimefun:" + path + "@wither_immune");
                            }
                            api.namedStorage().saveMachineOwner(locationKey(ctx), "wither-proof");
                            return true;
                        });
    }

    public static boolean witherProofMarked(SlimefunApi api, int x, int y, int z) {
        return api.namedStorage()
                .loadMachineOwner("minecraft:overworld@" + x + "," + y + "," + z)
                .filter("wither-proof"::equals)
                .isPresent();
    }

    private static boolean elevatorInteract(BlockInteractContext ctx) {
        StaticWorldEnvironmentView world = columnWorlds.get(ctx.playerId());
        if (world == null) {
            return false;
        }
        int x = ctx.x();
        int z = ctx.z();
        int currentY = ctx.y();
        int target = -1;
        for (int y = currentY + 1; y < currentY + 32; y++) {
            if (isElevator(world, x, y, z)) {
                target = y;
                break;
            }
        }
        if (target < 0) {
            for (int y = currentY - 1; y > currentY - 32; y--) {
                if (isElevator(world, x, y, z)) {
                    target = y;
                    break;
                }
            }
        }
        if (target < 0 || target == currentY) {
            return false;
        }
        elevatorTeleports.put(ctx.playerId(), target);
        return true;
    }

    private static boolean isElevator(StaticWorldEnvironmentView world, int x, int y, int z) {
        return world.blockIdAt(x, y, z)
                .filter(id -> id.contains("elevator_plate"))
                .isPresent();
    }

    private static String locationKey(BlockInteractContext ctx) {
        return "minecraft:overworld@" + ctx.x() + "," + ctx.y() + "," + ctx.z();
    }

    public static void clearProofStateForTests() {
        columnWorlds.clear();
        elevatorTeleports.clear();
    }
}