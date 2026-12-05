package io.github.imazere.slimefun.api.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ItemRegistryTest {
    @Test
    void registerAndLookup() {
        ItemRegistry registry = new ItemRegistry();
        SlimefunItemId id = SlimefunItemId.parse("slimefun:test_dust");
        SlimefunItem item = new SlimefunItem(id, "Test Dust");

        registry.register(item);

        assertEquals(1, registry.size());
        assertTrue(registry.get(id).isPresent());
        assertEquals("Test Dust", registry.get("slimefun:test_dust").orElseThrow().getDisplayName());
    }

    @Test
    void rejectsDuplicateAndFrozen() {
        ItemRegistry registry = new ItemRegistry();
        SlimefunItemId id = SlimefunItemId.parse("addon:widget");
        registry.register(new SlimefunItem(id, "Widget"));

        assertThrows(IllegalStateException.class, () -> registry.register(new SlimefunItem(id, "Other")));

        registry.freeze();
        assertTrue(registry.isFrozen());
        assertThrows(
                IllegalStateException.class,
                () -> registry.register(new SlimefunItem(SlimefunItemId.parse("addon:other"), "Other")));
    }

    @Test
    void parsesDefaultNamespace() {
        SlimefunItemId id = SlimefunItemId.parse("iron_dust");
        assertEquals("slimefun", id.namespace());
        assertEquals("iron_dust", id.path());
        assertFalse(id.toString().isBlank());
    }
}
