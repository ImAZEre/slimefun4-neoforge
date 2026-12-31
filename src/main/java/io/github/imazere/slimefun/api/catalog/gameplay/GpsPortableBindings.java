package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.event.ItemUseContext;
import io.github.imazere.slimefun.api.gps.GpsWaypointStore;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

/** GPS marker / portable teleporter item-use (NeoForge {@code GpsGameEvents} parity). */
public final class GpsPortableBindings {
    private static final Set<SlimefunApi> REGISTERED =
            Collections.newSetFromMap(new IdentityHashMap<>());

    private static final Map<UUID, TeleportTarget> LAST_TELEPORT = new java.util.concurrent.ConcurrentHashMap<>();

    private GpsPortableBindings() {}

    public record TeleportTarget(String dimension, int x, int y, int z) {}

    public static void register(SlimefunApi api) {
        synchronized (GpsPortableBindings.class) {
            if (!REGISTERED.add(api)) {
                return;
            }
            api.listeners()
                    .onItemUse(SlimefunItemId.parse("slimefun:gps_marker_tool"), ctx -> onMarker(api, ctx));
            api.listeners()
                    .onItemUse(
                            SlimefunItemId.parse("slimefun:portable_teleporter"), ctx -> onPortableTeleport(api, ctx));
            api.listeners()
                    .onItemUse(
                            SlimefunItemId.parse("slimefun:gps_emergency_transmitter"),
                            ctx -> onPortableTeleport(api, ctx));
        }
    }

    private static boolean onMarker(SlimefunApi api, ItemUseContext context) {
        GpsWaypointStore.Waypoint waypoint = new GpsWaypointStore.Waypoint(
                "home",
                "minecraft:overworld",
                context.targetX().orElse(0),
                context.targetY().orElse(64),
                context.targetZ().orElse(0));
        api.gpsWaypoints().put(context.playerId(), waypoint);
        return true;
    }

    private static boolean onPortableTeleport(SlimefunApi api, ItemUseContext context) {
        Objects.requireNonNull(api, "api");
        return api.gpsWaypoints()
                .get(context.playerId(), "home")
                .map(wp -> {
                    LAST_TELEPORT.put(
                            context.playerId(),
                            new TeleportTarget(wp.dimension(), wp.x(), wp.y(), wp.z()));
                    return true;
                })
                .orElse(false);
    }

    public static TeleportTarget lastTeleport(UUID playerId) {
        return LAST_TELEPORT.get(playerId);
    }

    static void clearProofStateForTests() {
        LAST_TELEPORT.clear();
    }
}