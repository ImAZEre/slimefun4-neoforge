package io.github.imazere.slimefun.api.catalog.gameplay;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

class CoreMachineBehaviorsTest {
    @Test
    void registersHighTrafficMachineDefinitions() {
        SlimefunApi api = SlimefunApi.createDefault();
        CoreMachineBehaviors pack = CoreMachineBehaviors.register(api);

        assertTrue(pack.generatorCount() >= 13);
        assertTrue(pack.consumerCount() >= 55);
        assertTrue(pack.idleCount() >= 20);
        assertTrue(pack.furnaceCount() >= 13);
        assertTrue(pack.machineIds().size() >= 120);

        assertTrue(api.machineDefinitions()
                .get(SlimefunItemId.parse("slimefun:coal_generator"))
                .isPresent());
        assertTrue(api.machineDefinitions()
                .get(SlimefunItemId.parse("slimefun:electric_ore_grinder"))
                .isPresent());
        assertTrue(api.machineDefinitions()
                .get(SlimefunItemId.parse("slimefun:solar_generator_4"))
                .isPresent());
        assertTrue(api.machineDefinitions()
                .get(SlimefunItemId.parse("slimefun:enhanced_furnace"))
                .isPresent());
        assertTrue(api.machineDefinitions()
                .get(SlimefunItemId.parse("slimefun:cargo_manager"))
                .isPresent());
        assertTrue(api.machineDefinitions()
                .get(SlimefunItemId.parse("slimefun:carbon_press"))
                .isPresent());
        assertTrue(api.machineDefinitions()
                .get(SlimefunItemId.parse("slimefun:freezer"))
                .isPresent());
        assertTrue(api.machineDefinitions()
                .get(SlimefunItemId.parse("slimefun:nuclear_reactor"))
                .isPresent());
        assertTrue(api.machineDefinitions()
                .get(SlimefunItemId.parse("slimefun:gps_transmitter"))
                .isPresent());
        assertTrue(api.machineDefinitions()
                .get(SlimefunItemId.parse("slimefun:reactor_access_port"))
                .isPresent());
        assertTrue(api.machineDefinitions()
                .get(SlimefunItemId.parse("slimefun:block_placer"))
                .isPresent());
        assertTrue(api.machineDefinitions()
                .get(SlimefunItemId.parse("slimefun:android_interface_items"))
                .isPresent());
        assertTrue(api.machineDefinitions()
                .get(SlimefunItemId.parse("slimefun:programmable_android"))
                .isPresent());
        assertTrue(api.machineDefinitions()
                .get(SlimefunItemId.parse("slimefun:output_chest"))
                .isPresent());
        assertTrue(api.machineDefinitions()
                .get(SlimefunItemId.parse("slimefun:infused_hopper"))
                .isPresent());
        assertTrue(pack.machineIds().size() >= 130);

        assertNotNull(pack.generator("coal_generator"));
        assertTrue(pack.generator("coal_generator").energy().capacity() >= 64L);
        assertNotNull(pack.consumer("electric_smeltery"));
        assertNotNull(pack.consumer("carbon_press"));
        assertNotNull(pack.generator("nuclear_reactor"));
        assertNotNull(pack.furnace("enhanced_furnace"));
        assertTrue(pack.furnace("enhanced_furnace").processingSpeed() >= 1);
        assertTrue(pack.furnace("carbonado_edged_furnace").processingSpeed() >= 20);
    }
}
