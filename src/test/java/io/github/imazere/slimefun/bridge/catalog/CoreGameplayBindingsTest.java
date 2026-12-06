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

        assertTrue(pack.boundMachines().size() >= 130);
        assertTrue(pack.boundBlocks().size() >= 18);
        assertTrue(pack.boundItems().size() >= 40);
        assertTrue(pack.totalBound() >= 190);

        assertTrue(bridge.isBound(SlimefunItemId.parse("slimefun:coal_generator")));
        assertTrue(bridge.isBound(SlimefunItemId.parse("slimefun:smeltery")));
        assertTrue(bridge.isBound(SlimefunItemId.parse("slimefun:grind_stone")));
        assertTrue(bridge.isBound(SlimefunItemId.parse("slimefun:gold_pan")));
        assertTrue(bridge.isBound(SlimefunItemId.parse("slimefun:electric_ore_grinder")));
        assertTrue(bridge.isBound(SlimefunItemId.parse("slimefun:cargo_manager")));
        assertTrue(bridge.isBound(SlimefunItemId.parse("slimefun:carbon_press")));
        assertTrue(bridge.isBound(SlimefunItemId.parse("slimefun:freezer")));
        assertTrue(bridge.isBound(SlimefunItemId.parse("slimefun:armor_forge")));
        assertTrue(bridge.isBound(SlimefunItemId.parse("slimefun:ancient_altar")));
        assertTrue(bridge.isBound(SlimefunItemId.parse("slimefun:gps_transmitter")));
        assertTrue(bridge.isBound(SlimefunItemId.parse("slimefun:gps_marker_tool")));
        assertTrue(bridge.isBound(SlimefunItemId.parse("slimefun:nuclear_reactor")));
        assertTrue(bridge.isBound(SlimefunItemId.parse("slimefun:trash_can_block")));
        assertTrue(bridge.isBound(SlimefunItemId.parse("slimefun:block_placer")));
        assertTrue(bridge.isBound(SlimefunItemId.parse("slimefun:elevator_plate")));
        assertTrue(bridge.isBound(SlimefunItemId.parse("slimefun:cooler")));
        assertTrue(bridge.isBound(SlimefunItemId.parse("slimefun:reactor_collant_cell")));
        assertTrue(bridge.isBound(SlimefunItemId.parse("slimefun:android_interface_items")));
        assertTrue(bridge.isBound(SlimefunItemId.parse("slimefun:programmable_android")));
        assertTrue(bridge.isBound(SlimefunItemId.parse("slimefun:android_memory_core")));
        assertTrue(bridge.isBound(SlimefunItemId.parse("slimefun:aluminum_dust")));
        assertTrue(bridge.isBound(SlimefunItemId.parse("slimefun:aluminum_ingot")));
        assertTrue(bridge.isBound(SlimefunItemId.parse("slimefun:electric_motor")));
        assertTrue(bridge.isBound(SlimefunItemId.parse("slimefun:output_chest")));
        assertTrue(bridge.isBound(SlimefunItemId.parse("slimefun:infused_hopper")));
        assertTrue(api.menus().getPreset(SlimefunItemId.parse("slimefun:coal_generator")).isPresent());
        assertTrue(api.menus().getPreset(SlimefunItemId.parse("slimefun:carbon_press")).isPresent());
        assertTrue(api.menus().getPreset(SlimefunItemId.parse("slimefun:enhanced_furnace")).isPresent());
        assertTrue(api.menus().getPreset(SlimefunItemId.parse("slimefun:programmable_android")).isPresent());
        assertTrue(api.multiblocks().get(SlimefunItemId.parse("slimefun:smeltery")).isPresent());
        assertTrue(api.multiblocks().get(SlimefunItemId.parse("slimefun:armor_forge")).isPresent());
    }
}
