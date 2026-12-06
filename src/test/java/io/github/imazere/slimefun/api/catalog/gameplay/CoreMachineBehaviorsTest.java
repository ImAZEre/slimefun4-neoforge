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

        assertTrue(pack.generatorCount() >= 11);
        assertTrue(pack.consumerCount() >= 20);
        assertTrue(pack.idleCount() >= 13);
        assertTrue(pack.machineIds().size() >= 50);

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

        assertNotNull(pack.generator("coal_generator"));
        assertTrue(pack.generator("coal_generator").energy().capacity() >= 64L);
        assertNotNull(pack.consumer("electric_smeltery"));
    }
}
