package io.github.imazere.slimefun.bridge.geo;

import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.catalog.gameplay.GeoScanBindings;
import io.github.imazere.slimefun.api.geo.GeoResource;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.bridge.inventory.LogicalItemStackBridge;

/**
 * Portable / GPS geo scanners with biome-aware chunk supply seeding.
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
        ItemStack stack = event.getItemStack();
        Optional<SlimefunItemId> id = LogicalItemStackBridge.fromItemStack(stack).slimefunId();
        if (id.isEmpty()) {
            return;
        }
        String path = id.get().path();
        if (!"portable_geo_scanner".equals(path) && !"gps_geo_scanner".equals(path)) {
            return;
        }
        BlockPos pos = event.getPos();
        Holder<Biome> biome = serverLevel.getBiome(pos);
        Optional<String> biomeId =
                biome.unwrapKey().map(ResourceKey::identifier).map(Object::toString);
        GeoResource.Dimension dimension = dimensionOf(serverLevel);
        GeoScanBindings.scanChunk(
                Slimefun.api(),
                serverLevel.dimension().identifier().toString(),
                pos.getX(),
                pos.getZ(),
                dimension,
                biomeId);
        event.setCanceled(true);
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
