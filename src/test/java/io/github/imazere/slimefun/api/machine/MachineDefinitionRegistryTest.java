package io.github.imazere.slimefun.api.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.energy.EnergyNodeType;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

class MachineDefinitionRegistryTest {
    @Test
    void registerAndLookup() {
        MachineDefinitionRegistry registry = new MachineDefinitionRegistry();
        SlimefunItemId id = SlimefunItemId.parse("slimefun:bridge_generator");
        MachineDefinition definition = MachineDefinition.builder(id)
                .energy(EnergyNodeType.GENERATOR, 1000)
                .logic(ctx -> () -> 1)
                .build();

        registry.register(definition);
        assertTrue(registry.isRegistered(id));
        assertEquals(definition, registry.get(id).orElseThrow());
        assertEquals(1, registry.size());
        assertThrows(IllegalStateException.class, () -> registry.register(definition));
    }

    @Test
    void builderRequiresEnergyOrLogic() {
        assertThrows(
                IllegalStateException.class,
                () -> MachineDefinition.builder(SlimefunItemId.parse("slimefun:empty")).build());
    }
}
