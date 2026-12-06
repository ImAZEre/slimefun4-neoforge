package io.github.imazere.slimefun.bridge.catalog;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import net.neoforged.neoforge.registries.DeferredRegister;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.bridge.item.MinecraftItemBridge;

class CoreGameplayBindingsTest {
    @Test
    void bindsCatalogMachinesBlocksAndTools() {
        SlimefunApi api = SlimefunApi.createDefault();
        DeferredRegister.Items items = DeferredRegister.createItems("slimefun");
        DeferredRegister.Blocks blocks = DeferredRegister.createBlocks("slimefun");
        MinecraftItemBridge bridge = new MinecraftItemBridge("slimefun", items, blocks);

        CoreGameplayBindings pack = CoreGameplayBindings.apply(api, bridge);

        assertTrue(pack.boundMachines().size() >= 50);
        assertTrue(pack.boundBlocks().size() >= 5);
        assertTrue(pack.boundItems().size() >= 8);
        assertTrue(pack.totalBound() >= 60);

        assertTrue(bridge.isBound(SlimefunItemId.parse("slimefun:coal_generator")));
        assertTrue(bridge.isBound(SlimefunItemId.parse("slimefun:smeltery")));
        assertTrue(bridge.isBound(SlimefunItemId.parse("slimefun:grind_stone")));
        assertTrue(bridge.isBound(SlimefunItemId.parse("slimefun:gold_pan")));
        assertTrue(bridge.isBound(SlimefunItemId.parse("slimefun:electric_ore_grinder")));
        assertTrue(bridge.isBound(SlimefunItemId.parse("slimefun:cargo_manager")));
        assertTrue(api.menus().getPreset(SlimefunItemId.parse("slimefun:coal_generator")).isPresent());
        assertTrue(api.multiblocks().get(SlimefunItemId.parse("slimefun:smeltery")).isPresent());
    }
}
