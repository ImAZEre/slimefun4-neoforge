package io.github.imazere.slimefun.bridge.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.equipment.Equippable;
import net.neoforged.neoforge.registries.DeferredRegister;

import io.github.imazere.slimefun.api.item.ItemRegistry;
import io.github.imazere.slimefun.api.item.SlimefunItem;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

class MinecraftItemBridgeTest {
    @Test
    void registerBoundItemTracksBinding() {
        DeferredRegister.Items items = DeferredRegister.createItems("slimefun");
        DeferredRegister.Blocks blocks = DeferredRegister.createBlocks("slimefun");
        MinecraftItemBridge bridge = new MinecraftItemBridge("slimefun", items, blocks);
        ItemRegistry registry = new ItemRegistry();

        SlimefunItem dust = new SlimefunItem(SlimefunItemId.parse("slimefun:unit_dust"), "Unit Dust");
        MinecraftItemBinding binding = bridge.registerBoundItem(registry, dust);

        assertEquals(1, registry.size());
        assertEquals(1, bridge.size());
        assertTrue(bridge.isBound(dust.getId()));
        assertFalse(binding.hasBlock());
        assertEquals(dust.getId(), binding.id());
    }

    @Test
    void registerBoundBlockCreatesBlockBinding() {
        DeferredRegister.Items items = DeferredRegister.createItems("slimefun");
        DeferredRegister.Blocks blocks = DeferredRegister.createBlocks("slimefun");
        MinecraftItemBridge bridge = new MinecraftItemBridge("slimefun", items, blocks);
        ItemRegistry registry = new ItemRegistry();

        SlimefunItem marker =
                new SlimefunItem(SlimefunItemId.parse("slimefun:unit_marker"), "Unit Marker");
        MinecraftItemBinding binding = bridge.registerBoundBlock(registry, marker);

        assertTrue(binding.hasBlock());
        assertTrue(binding.block().isPresent());
        assertEquals(1, items.getEntries().size());
        assertEquals(1, blocks.getEntries().size());
    }

    @Test
    void registerBoundArmorAppliesEquippableComponent() {
        DeferredRegister.Items items = DeferredRegister.createItems("slimefun");
        DeferredRegister.Blocks blocks = DeferredRegister.createBlocks("slimefun");
        MinecraftItemBridge bridge = new MinecraftItemBridge("slimefun", items, blocks);
        ItemRegistry registry = new ItemRegistry();

        SlimefunItem helmet =
                new SlimefunItem(SlimefunItemId.parse("slimefun:unit_helmet"), "Unit Helmet");
        MinecraftItemBinding binding =
                bridge.registerBoundArmor(registry, helmet, EquipmentSlot.HEAD);

        assertEquals(1, registry.size());
        assertFalse(binding.hasBlock());
        assertEquals(helmet.getId(), binding.id());
        assertEquals(1, items.getEntries().size());
        assertEquals(0, blocks.getEntries().size());
        assertEquals(EquipmentSlot.HEAD, Equippable.builder(EquipmentSlot.HEAD).build().slot());
    }

    @Test
    void rejectsForeignNamespaceAndDuplicates() {
        DeferredRegister.Items items = DeferredRegister.createItems("slimefun");
        DeferredRegister.Blocks blocks = DeferredRegister.createBlocks("slimefun");
        MinecraftItemBridge bridge = new MinecraftItemBridge("slimefun", items, blocks);
        ItemRegistry registry = new ItemRegistry();

        SlimefunItem foreign = new SlimefunItem(SlimefunItemId.parse("other:widget"), "Widget");
        assertThrows(IllegalArgumentException.class, () -> bridge.registerBoundItem(registry, foreign));

        SlimefunItem local = new SlimefunItem(SlimefunItemId.parse("slimefun:widget"), "Widget");
        bridge.registerBoundItem(registry, local);
        assertThrows(IllegalStateException.class, () -> bridge.bindItem(local));
    }
}
