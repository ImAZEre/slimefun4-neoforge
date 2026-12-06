package io.github.imazere.slimefun.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.item.SlimefunItem;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

class SlimefunApiTest {
    @Test
    void createDefaultWiresServices() {
        SlimefunApi api = SlimefunApi.createDefault();
        assertNotNull(api.items());
        assertNotNull(api.recipes());
        assertNotNull(api.ticker());
        assertNotNull(api.energy());
        assertNotNull(api.persistence());
        assertNotNull(api.machineDefinitions());
        assertNotNull(api.worldMachines());
        assertNotNull(api.menus());
        assertNotNull(api.multiblocks());
        assertNotNull(api.listeners());
        assertNotNull(api.guide());
        assertNotNull(api.fluids());
        assertNotNull(api.combat());
        assertNotNull(api.foods());
        assertNotNull(api.wireless());
        assertNotNull(api.storage());
        assertNotNull(api.worldgen());
        assertNotNull(api.catalog());
        assertTrue(api.catalog().size() >= 500);
        assertTrue(api.items().size() >= api.catalog().size());
        assertTrue(api.guide().researches().size() >= 200);
        assertTrue(api.guide().itemGroups().size() >= 5);
        assertTrue(api.recipes().size() >= 8);
        assertTrue(api.recipes().getType("slimefun:compressor").isPresent());
        assertTrue(api.recipes().getType("slimefun:gold_pan").isPresent());
        assertTrue(api.guide().researches().get(SlimefunItemId.parse("slimefun:steel")).isPresent());

        api.items().register(new SlimefunItem(SlimefunItemId.parse("slimefun:smoke"), "Smoke"));
        assertEquals(api.catalog().size() + 1, api.items().size());
        assertEquals(0, api.worldMachines().size());
        assertEquals(0, api.listeners().itemUseListenerCount());
        assertEquals(0, api.fluids().tankCount());
        assertEquals(0, api.worldgen().size());
    }
}
