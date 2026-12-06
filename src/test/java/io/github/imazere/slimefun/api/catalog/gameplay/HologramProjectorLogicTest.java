package io.github.imazere.slimefun.api.catalog.gameplay;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.machine.MachineLocation;
import io.github.imazere.slimefun.api.persistence.NamedWorldStorage;
import io.github.imazere.slimefun.api.persistence.WorldPersistenceHooks;

class HologramProjectorLogicTest {
    @Test
    void persistsTextAndOffset() {
        WorldPersistenceHooks hooks = new WorldPersistenceHooks();
        NamedWorldStorage named = new NamedWorldStorage(hooks);
        MachineLocation loc = MachineLocation.of("minecraft:overworld", 1, 70, 2);
        HologramProjectorLogic logic = new HologramProjectorLogic("hologram", () -> loc, named);
        logic.setText("Hello");
        logic.setOffset(1.2d);

        HologramProjectorLogic reloaded = new HologramProjectorLogic("hologram", () -> loc, named);
        assertEquals("Hello", reloaded.text());
        assertEquals(1.2d, reloaded.offset(), 1.0E-6);
    }
}
