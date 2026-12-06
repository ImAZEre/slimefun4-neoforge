package io.github.imazere.slimefun.api.catalog.gameplay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.persistence.WorldPersistenceHooks;

class BackpackPersistenceTest {
    @Test
    void snapshotsAndRestoresThroughWorldPersistence() {
        WorldPersistenceHooks hooks = new WorldPersistenceHooks();
        BackpackInventoryStore store = new BackpackInventoryStore();
        store.bindPersistence(hooks);

        UUID id = UUID.randomUUID();
        SlimefunItemId item = SlimefunItemId.parse("slimefun:medium_backpack");
        BlockMenu menu = store.openOrCreate(id, item);
        menu.set(2, LogicalItemStack.ofSlimefun(SlimefunItemId.parse("slimefun:salt"), 7));
        store.save(id);

        BackpackInventoryStore reloaded = new BackpackInventoryStore();
        reloaded.bindPersistence(hooks);
        BlockMenu again = reloaded.openOrCreate(id, item);
        assertEquals(7, again.get(2).count());
        assertTrue(hooks.load(BackpackInventoryStore.PERSIST_PREFIX + id).isPresent());
    }
}
