package io.github.imazere.slimefun.api.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class NamedWorldStorageTest {
    @Test
    void barrelAndWarpRoundTrip() {
        WorldPersistenceHooks hooks = new WorldPersistenceHooks();
        NamedWorldStorage named = new NamedWorldStorage(hooks);

        named.saveBarrel("minecraft:overworld@1,64,1", "stone:16");
        named.saveWarp("home", "minecraft:overworld@0,70,0");

        assertEquals("stone:16", named.loadBarrel("minecraft:overworld@1,64,1").orElseThrow());
        assertEquals("minecraft:overworld@0,70,0", named.loadWarp("home").orElseThrow());
        assertTrue(named.removeWarp("home"));
        assertTrue(named.loadWarp("home").isEmpty());
        assertEquals(1, hooks.size());
    }
}
