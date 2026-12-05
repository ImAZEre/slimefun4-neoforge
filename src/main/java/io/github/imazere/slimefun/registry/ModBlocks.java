package io.github.imazere.slimefun.registry;

import net.neoforged.neoforge.registries.DeferredRegister;

import io.github.imazere.slimefun.Slimefun;

/**
 * NeoForge block deferred register for the core {@code slimefun} namespace.
 *
 * <p>Entries are added through {@link io.github.imazere.slimefun.bridge.item.MinecraftItemBridge}.
 */
public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Slimefun.MOD_ID);

    private ModBlocks() {}
}
