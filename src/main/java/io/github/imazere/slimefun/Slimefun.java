package io.github.imazere.slimefun;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

/**
 * NeoForge entry point for Slimefun (core).
 * Scaffold only — no ported gameplay logic yet.
 */
@Mod(Slimefun.MOD_ID)
public class Slimefun {
    public static final String MOD_ID = "slimefun";
    public static final Logger LOGGER = LogUtils.getLogger();

    public Slimefun(IEventBus modEventBus, ModContainer modContainer) {
        LOGGER.info("Slimefun NeoForge scaffold loaded (mod id: {})", MOD_ID);
    }
}
