package io.github.imazere.slimefun;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

import io.github.imazere.slimefun.api.SlimefunApi;

/**
 * NeoForge entry point for Slimefun (core).
 *
 * <p>Hosts the public {@link SlimefunApi} facade used by addons. Gameplay content is not
 * registered here yet — this PR only establishes API foundations.
 */
@Mod(Slimefun.MOD_ID)
public class Slimefun {
    public static final String MOD_ID = "slimefun";
    public static final Logger LOGGER = LogUtils.getLogger();

    private static Slimefun instance;

    private final SlimefunApi api;

    public Slimefun(IEventBus modEventBus, ModContainer modContainer) {
        instance = this;
        this.api = SlimefunApi.createDefault();
        LOGGER.info("Slimefun NeoForge API foundations loaded (mod id: {})", MOD_ID);
    }

    public SlimefunApi getApi() {
        return api;
    }

    /**
     * Returns the loaded mod instance.
     *
     * @throws IllegalStateException if the mod has not been constructed yet
     */
    public static Slimefun getInstance() {
        if (instance == null) {
            throw new IllegalStateException("Slimefun is not loaded yet");
        }
        return instance;
    }

    /**
     * Convenience for addons: {@code Slimefun.api()} instead of {@code getInstance().getApi()}.
     */
    public static SlimefunApi api() {
        return getInstance().getApi();
    }
}
