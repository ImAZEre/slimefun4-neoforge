package io.github.imazere.slimefun.bridge.guide;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.guide.ResearchProgressStore;

/**
 * Loads / saves research unlocks into overworld {@link ResearchProgressSavedData}.
 */
@EventBusSubscriber(modid = Slimefun.MOD_ID)
public final class ResearchProgressGameEvents {
    private static ResearchProgressSavedData boundData;

    private ResearchProgressGameEvents() {}

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        MinecraftServer server = event.getServer();
        ServerLevel overworld = server.overworld();
        ResearchProgressSavedData data = overworld.getDataStorage().computeIfAbsent(ResearchProgressSavedData.TYPE);
        ResearchProgressStore store = Slimefun.api().guide().progress();
        data.pushTo(store);
        boundData = data;
        store.setChangeListener(() -> {
            if (boundData != null) {
                boundData.pullFrom(store);
            }
        });
        Slimefun.LOGGER.info(
                "Loaded research progress for {} players from SavedData", store.playerCount());
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        ResearchProgressStore store = Slimefun.api().guide().progress();
        if (boundData != null) {
            boundData.pullFrom(store);
        }
        store.clearChangeListener();
        boundData = null;
    }
}
