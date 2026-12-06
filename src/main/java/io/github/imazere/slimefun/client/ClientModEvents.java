package io.github.imazere.slimefun.client;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.client.guide.GuideBookScreen;
import io.github.imazere.slimefun.registry.ModMenuTypes;

/**
 * Client-only registrations (custom guide Screen).
 */
@EventBusSubscriber(modid = Slimefun.MOD_ID, value = Dist.CLIENT)
public final class ClientModEvents {
    private ClientModEvents() {}

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenuTypes.GUIDE.get(), GuideBookScreen::new);
    }
}
