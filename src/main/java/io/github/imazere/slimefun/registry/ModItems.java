package io.github.imazere.slimefun.registry;

import net.neoforged.neoforge.registries.DeferredRegister;

import io.github.imazere.slimefun.Slimefun;

/**
 * NeoForge item deferred register for the core {@code slimefun} namespace.
 *
 * <p>Entries are added through {@link io.github.imazere.slimefun.bridge.item.MinecraftItemBridge}.
 */
public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Slimefun.MOD_ID);

    private ModItems() {}
}
