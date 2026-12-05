package io.github.imazere.slimefun.api.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class WorldPersistenceHooksTest {
    @Test
    void saveAndLoadCurrentVersion() {
        WorldPersistenceHooks hooks = new WorldPersistenceHooks();
        PersistedPayload payload = PersistedPayload.ofCurrent("{\"charge\":12}");

        hooks.save("overworld@0,64,0", payload);

        assertTrue(hooks.load("overworld@0,64,0").isPresent());
        assertEquals(PersistenceVersion.CURRENT, hooks.load("overworld@0,64,0").orElseThrow().version());
        assertEquals("{\"charge\":12}", hooks.load("overworld@0,64,0").orElseThrow().data());
    }

    @Test
    void rejectsUnsupportedVersion() {
        WorldPersistenceHooks hooks = new WorldPersistenceHooks();
        assertThrows(
                IllegalArgumentException.class,
                () -> hooks.save("key", new PersistedPayload(999, "nope")));
    }
}
