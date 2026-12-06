package io.github.imazere.slimefun.api.catalog.gameplay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

class BackpackInventoryStoreTest {
    @Test
    void opensSizedMenusAndPersistsContents() {
        BackpackInventoryStore store = new BackpackInventoryStore();
        SlimefunItemId id = SlimefunItemId.parse("slimefun:small_backpack");
        assertEquals(9, BackpackSpec.get(id).orElseThrow().size());

        UUID backpackId = UUID.randomUUID();
        BlockMenu menu = store.openOrCreate(backpackId, id);
        assertEquals(9, menu.size());
        menu.set(0, LogicalItemStack.ofSlimefun(SlimefunItemId.parse("slimefun:salt"), 3));

        BlockMenu again = store.openOrCreate(backpackId, id);
        assertEquals(3, again.get(0).count());
        assertTrue(store.liveCount() >= 1);
    }
}
