package io.github.imazere.slimefun.api.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.item.SlimefunItemId;

class BlockMenuTest {
    @Test
    void insertAndExtractRespectSlotRoles() {
        SlimefunItemId id = SlimefunItemId.parse("slimefun:bridge_generator");
        BlockMenuPreset preset = BlockMenuPreset.builder(id)
                .title("Gen")
                .rows(3)
                .inputSlots(0, 1)
                .outputSlots(2)
                .slot(3, MenuSlotRole.DECORATION)
                .build();
        BlockMenu menu = new BlockMenu(preset);

        LogicalItemStack iron = LogicalItemStack.ofVanilla("minecraft:iron_ingot", 10);
        assertEquals(0, menu.insert(iron));
        assertEquals(10, menu.get(0).count());

        LogicalItemStack out = LogicalItemStack.ofVanilla("minecraft:gold_ingot", 5);
        menu.set(2, out);
        LogicalItemStack taken = menu.extract(out, 3);
        assertEquals(3, taken.count());
        assertEquals(2, menu.get(2).count());

        assertThrows(
                IllegalArgumentException.class,
                () -> menu.set(3, LogicalItemStack.ofVanilla("minecraft:dirt", 1)));
    }

    @Test
    void statusSlotAcceptsDisplayStacksButNotExtractable() {
        SlimefunItemId id = SlimefunItemId.parse("slimefun:command_hub");
        BlockMenuPreset preset = BlockMenuPreset.builder(id)
                .title("Active Devices")
                .rows(1)
                .slot(0, MenuSlotRole.STATUS)
                .build();
        BlockMenu menu = new BlockMenu(preset);
        LogicalItemStack icon = LogicalItemStack.ofVanilla("minecraft:redstone_block", 1);
        menu.set(0, icon);
        assertEquals(1, menu.get(0).count());
        assertTrue(menu.extract(icon, 1).isEmpty());
        assertTrue(preset.slot(0).orElseThrow().isClickLocked());
    }

    @Test
    void registryTracksPresetsAndLiveMenus() {
        BlockMenuRegistry registry = new BlockMenuRegistry();
        SlimefunItemId id = SlimefunItemId.parse("slimefun:demo");
        registry.registerPreset(BlockMenuPreset.builder(id).rows(1).build());
        assertTrue(registry.hasPreset(id));

        var location = io.github.imazere.slimefun.api.machine.MachineLocation.of("overworld@0,64,0");
        BlockMenu menu = registry.create(location, id);
        assertEquals(9, menu.size());
        assertEquals(1, registry.liveMenuCount());
        assertTrue(registry.remove(location));
        assertEquals(0, registry.liveMenuCount());
    }

    @Test
    void registryStoresMachineMenuHooks() {
        BlockMenuRegistry registry = new BlockMenuRegistry();
        SlimefunItemId id = SlimefunItemId.parse("slimefun:workbench");
        registry.registerPreset(
                BlockMenuPreset.builder(id).rows(5).inputSlots(10).outputSlots(24).build());
        MachineMenuHook hook = new MachineMenuHook() {};
        registry.registerHook(id, hook);
        assertTrue(registry.hook(id).isPresent());
        assertEquals(hook, registry.hook(id).orElseThrow());
        assertThrows(IllegalStateException.class, () -> registry.registerHook(id, hook));
    }
}
