package io.github.imazere.slimefun.bridge.geo;

import java.util.Optional;
import java.util.OptionalInt;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.catalog.gameplay.GeoScanBindings;
import io.github.imazere.slimefun.api.geo.ChunkGeoSupplies;
import io.github.imazere.slimefun.api.geo.GeoResource;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.bridge.inventory.LogicalItemStackBridge;
import io.github.imazere.slimefun.bridge.machine.MachineBlock;

/**
 * Portable / GPS geo scanners with biome-aware chunk supply seeding + chat feedback.
 */
@EventBusSubscriber(modid = Slimefun.MOD_ID)
public final class GeoScanGameEvents {
    private GeoScanGameEvents() {}

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Level level = event.getLevel();
        if (level.isClientSide() || !(level instanceof ServerLevel serverLevel)) {
            return;
        }
        BlockPos pos = event.getPos();
        Optional<String> scannerPath = scannerPathFromItem(event.getItemStack());
        if (scannerPath.isEmpty()) {
            scannerPath = scannerPathFromBlock(serverLevel.getBlockState(pos));
        }
        if (scannerPath.isEmpty()) {
            return;
        }
        if (!"portable_geo_scanner".equals(scannerPath.get()) && !"gps_geo_scanner".equals(scannerPath.get())) {
            return;
        }
        Holder<Biome> biome = serverLevel.getBiome(pos);
        Optional<String> biomeId =
                biome.unwrapKey().map(ResourceKey::identifier).map(Object::toString);
        GeoResource.Dimension dimension = dimensionOf(serverLevel);
        String dimensionKey = serverLevel.dimension().identifier().toString();
        GeoScanBindings.scanChunk(
                Slimefun.api(), dimensionKey, pos.getX(), pos.getZ(), dimension, biomeId);
        reportSupplies(event.getEntity(), dimensionKey, pos.getX() >> 4, pos.getZ() >> 4, biomeId);
        event.setCanceled(true);
    }

    private static void reportSupplies(
            Player player, String dimensionKey, int chunkX, int chunkZ, Optional<String> biomeId) {
        ChunkGeoSupplies.ChunkKey chunk =
                new ChunkGeoSupplies.ChunkKey(dimensionKey, chunkX, chunkZ);
        ChunkGeoSupplies supplies = Slimefun.api().geoSupplies();
        player.sendSystemMessage(Component.literal("§aGEO Scan complete"
                + biomeId.map(b -> " §7(" + b + ")").orElse("")
                + "§a:"));
        boolean any = false;
        for (GeoResource resource : Slimefun.api().geo().all()) {
            OptionalInt amount = supplies.get(chunk, resource.key());
            if (amount.isEmpty()) {
                continue;
            }
            any = true;
            int value = amount.getAsInt();
            String color = value > 0 ? "§e" : "§8";
            player.sendSystemMessage(
                    Component.literal(color + "  " + resource.displayName() + ": §f" + value));
        }
        if (!any) {
            player.sendSystemMessage(Component.literal("§7  No resources registered."));
        }
    }

    private static Optional<String> scannerPathFromItem(ItemStack stack) {
        return LogicalItemStackBridge.fromItemStack(stack).slimefunId().map(SlimefunItemId::path);
    }

    private static Optional<String> scannerPathFromBlock(net.minecraft.world.level.block.state.BlockState state) {
        if (state.getBlock() instanceof MachineBlock machineBlock) {
            return Optional.of(machineBlock.slimefunId().path());
        }
        return Optional.empty();
    }

    private static GeoResource.Dimension dimensionOf(ServerLevel level) {
        String id = level.dimension().identifier().toString();
        if (id.contains("nether")) {
            return GeoResource.Dimension.NETHER;
        }
        if (id.contains("end")) {
            return GeoResource.Dimension.END;
        }
        return GeoResource.Dimension.OVERWORLD;
    }
}
