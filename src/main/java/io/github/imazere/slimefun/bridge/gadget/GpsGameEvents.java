package io.github.imazere.slimefun.bridge.gadget;

import java.util.List;
import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.gps.GpsComplexityPool;
import io.github.imazere.slimefun.api.gps.GpsInventoryChecks;
import io.github.imazere.slimefun.api.gps.GpsWaypointStore;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.bridge.inventory.LogicalItemStackBridge;
import io.github.imazere.slimefun.bridge.machine.MachineBlock;

/**
 * Minimal GPS: marker tool saves a waypoint; portable teleporter / activation devices teleport;
 * death clones a {@code death} waypoint.
 */
@EventBusSubscriber(modid = Slimefun.MOD_ID)
public final class GpsGameEvents {
    private static final SlimefunItemId MARKER = Synced.id("gps_marker_tool");
    private static final SlimefunItemId PORTABLE = Synced.id("portable_teleporter");

    private GpsGameEvents() {}

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) {
            return;
        }
        ItemStack stack = event.getItemStack();
        Optional<SlimefunItemId> id = LogicalItemStackBridge.fromItemStack(stack).slimefunId();
        if (id.isEmpty()) {
            return;
        }
        if (MARKER.equals(id.get())) {
            saveWaypoint(player, "home");
            event.setCanceled(true);
        } else if (PORTABLE.equals(id.get())) {
            teleport(player);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Level level = event.getLevel();
        if (level.isClientSide()) {
            return;
        }
        Optional<SlimefunItemId> blockId = slimefunIdFromBlock(level.getBlockState(event.getPos()));
        if (blockId.isEmpty()) {
            return;
        }
        String path = blockId.get().path();
        if (path.startsWith("gps_activation") || path.equals("gps_teleportation_matrix")) {
            teleport(event.getEntity());
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS_SERVER);
        } else if (path.equals("gps_control_panel")) {
            listWaypoints(event.getEntity());
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS_SERVER);
        }
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        if (!event.isWasDeath()) {
            return;
        }
        Player original = event.getOriginal();
        if (!GpsInventoryChecks.carriesEmergencyTransmitter(original)) {
            return;
        }
        BlockPos pos = original.blockPosition();
        GpsWaypointStore.Waypoint wp = new GpsWaypointStore.Waypoint(
                "death",
                original.level().dimension().identifier().toString(),
                pos.getX(),
                pos.getY(),
                pos.getZ());
        Slimefun.api().gpsWaypoints().put(original.getUUID(), wp);
        persist(original);
    }

    private static void saveWaypoint(Player player, String name) {
        BlockPos pos = player.blockPosition();
        GpsWaypointStore.Waypoint wp = new GpsWaypointStore.Waypoint(
                name,
                player.level().dimension().identifier().toString(),
                pos.getX(),
                pos.getY(),
                pos.getZ());
        Slimefun.api().gpsWaypoints().put(player.getUUID(), wp);
        persist(player);
        player.sendSystemMessage(Component.literal(
                "§aGPS waypoint §e" + name + " §asaved at " + pos.getX() + "," + pos.getY() + "," + pos.getZ()));
    }

    private static void listWaypoints(Player player) {
        load(player);
        List<GpsWaypointStore.Waypoint> points = Slimefun.api().gpsWaypoints().list(player.getUUID());
        if (points.isEmpty()) {
            player.sendSystemMessage(Component.literal("§cNo GPS waypoints. Use the GPS Marker Tool."));
            return;
        }
        player.sendSystemMessage(Component.literal("§aGPS waypoints:"));
        for (GpsWaypointStore.Waypoint wp : points) {
            player.sendSystemMessage(Component.literal(
                    " §e" + wp.name() + " §7→ " + wp.dimension() + " " + wp.x() + "," + wp.y() + "," + wp.z()));
        }
    }

    private static void teleport(Player player) {
        load(player);
        Optional<GpsWaypointStore.Waypoint> wp = Synced.first(player);
        if (wp.isEmpty()) {
            player.sendSystemMessage(Component.literal("§cNo GPS waypoint set."));
            return;
        }
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        GpsWaypointStore.Waypoint target = wp.get();
        BlockPos from = player.blockPosition();
        long cost = GpsComplexityPool.teleportCost(target, from.getX(), from.getY(), from.getZ());
        long available = Slimefun.api().gpsComplexity().get(player.getUUID());
        if (!Slimefun.api().gpsComplexity().consume(player.getUUID(), cost)) {
            player.sendSystemMessage(Component.literal(
                    "§cNot enough GPS complexity (need " + cost + ", have " + available + ")."));
            return;
        }
        serverPlayer.teleportTo(target.x() + 0.5, target.y(), target.z() + 0.5);
        serverPlayer.sendSystemMessage(Component.literal(
                "§aTeleported to §e" + target.name() + " §7(-" + cost + " complexity)"));
    }

    private static void persist(Player player) {
        String blob = Slimefun.api().gpsWaypoints().encodeOwner(player.getUUID());
        Slimefun.api().namedStorage().saveGpsWaypoints(player.getUUID().toString(), blob);
    }

    private static void load(Player player) {
        Synced.load(player);
    }

    private static Optional<SlimefunItemId> slimefunIdFromBlock(BlockState state) {
        if (state.getBlock() instanceof MachineBlock machineBlock) {
            return Optional.of(machineBlock.slimefunId());
        }
        Identifier key = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        SlimefunItemId candidate = new SlimefunItemId(key.getNamespace(), key.getPath());
        try {
            if (Slimefun.getInstance().itemBridge().isBound(candidate)) {
                return Optional.of(candidate);
            }
        } catch (IllegalStateException ignored) {
            // unit tests
        }
        return Optional.empty();
    }

    private static final class Synced {
        private static SlimefunItemId id(String path) {
            return SlimefunItemId.parse("slimefun:" + path);
        }

        private static Optional<GpsWaypointStore.Waypoint> first(Player player) {
            return Slimefun.api().gpsWaypoints().first(player.getUUID());
        }

        private static void load(Player player) {
            Slimefun.api()
                    .namedStorage()
                    .loadGpsWaypoints(player.getUUID().toString())
                    .ifPresent(blob -> Slimefun.api().gpsWaypoints().decodeOwner(player.getUUID(), blob));
        }
    }
}
