package io.github.imazere.slimefun.bridge.gadget;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.catalog.gameplay.BackpackInventoryStore;
import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.inventory.BlockMenuPreset;
import io.github.imazere.slimefun.api.inventory.MenuSlotRole;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.persistence.PersistedPayload;

/** Per-instance cooler menus (27 slots), separate from {@link io.github.imazere.slimefun.api.catalog.gameplay.BackpackSpec}. */
public final class CoolerInventoryStore {
    public static final String PERSIST_PREFIX = "cooler:";
    private static final SlimefunItemId COOLER = SlimefunItemId.parse("slimefun:cooler");
    private static final BlockMenuPreset PRESET = buildPreset();

    private final Map<UUID, BlockMenu> menus = new LinkedHashMap<>();

    public BlockMenu openOrCreate(UUID coolerId) {
        Objects.requireNonNull(coolerId, "coolerId");
        BlockMenu existing = menus.get(coolerId);
        if (existing != null) {
            return existing;
        }
        BlockMenu menu = new BlockMenu(PRESET);
        loadSnapshot(coolerId, menu);
        menus.put(coolerId, menu);
        return menu;
    }

    public void save(UUID coolerId) {
        Objects.requireNonNull(coolerId, "coolerId");
        BlockMenu menu = menus.get(coolerId);
        if (menu == null) {
            return;
        }
        var hooks = Slimefun.api().persistence();
        if (hooks == null) {
            return;
        }
        hooks.save(PERSIST_PREFIX + coolerId, PersistedPayload.ofCurrent(BackpackInventoryStore.serialize(menu)));
    }

  public void saveAll() {
        for (UUID id : menus.keySet()) {
            save(id);
        }
    }

    private void loadSnapshot(UUID coolerId, BlockMenu menu) {
        var hooks = Slimefun.api().persistence();
        if (hooks == null) {
            return;
        }
        hooks.load(PERSIST_PREFIX + coolerId)
                .map(PersistedPayload::data)
                .ifPresent(data -> BackpackInventoryStore.deserializeInto(menu, data));
    }

    private static BlockMenuPreset buildPreset() {
        BlockMenuPreset.Builder builder = BlockMenuPreset.builder(COOLER).title("Cooler").size(27);
        for (int i = 0; i < 27; i++) {
            builder.slot(i, MenuSlotRole.BOTH);
        }
        return builder.build();
    }
}