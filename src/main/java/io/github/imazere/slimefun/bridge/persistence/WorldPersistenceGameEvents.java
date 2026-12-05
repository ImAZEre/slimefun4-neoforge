package io.github.imazere.slimefun.bridge.persistence;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.persistence.WorldPersistenceHooks;

/**
 * Loads / saves {@link WorldPersistenceHooks} into overworld SavedData.
 */
@EventBusSubscriber(modid = Slimefun.MOD_ID)
public final class WorldPersistenceGameEvents {
    private static WorldPersistenceSavedData boundData;

    private WorldPersistenceGameEvents() {}

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        MinecraftServer server = event.getServer();
        ServerLevel overworld = server.overworld();
        WorldPersistenceSavedData data =
                overworld.getDataStorage().computeIfAbsent(WorldPersistenceSavedData.TYPE);
        WorldPersistenceHooks hooks = Slimefun.api().persistence();
        data.pushTo(hooks);
        boundData = data;
        hooks.setChangeListener(() -> {
            if (boundData != null) {
                boundData.pullFrom(hooks);
            }
        });
        Slimefun.LOGGER.info("Loaded {} world persistence entries from SavedData", hooks.size());
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        WorldPersistenceHooks hooks = Slimefun.api().persistence();
        if (boundData != null) {
            boundData.pullFrom(hooks);
        }
        hooks.clearChangeListener();
        boundData = null;
    }
}
