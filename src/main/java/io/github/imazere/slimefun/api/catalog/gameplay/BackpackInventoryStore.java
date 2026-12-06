package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.inventory.BlockMenuPreset;
import io.github.imazere.slimefun.api.inventory.MenuSlotRole;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Live portable backpack inventories keyed by backpack instance UUID (upstream PlayerBackpack).
 *
 * <p>Contents live in-memory for the process; NeoForge persistence can snapshot via item NBT /
 * world storage later.
 */
public final class BackpackInventoryStore {
    private final Map<UUID, BlockMenu> menus = new LinkedHashMap<>();
    private final Map<SlimefunItemId, BlockMenuPreset> presets = new LinkedHashMap<>();

    public BackpackInventoryStore() {
        for (BackpackSpec spec : BackpackSpec.all().values()) {
            presets.put(spec.id(), buildPreset(spec));
        }
    }

    public Optional<BlockMenuPreset> preset(SlimefunItemId id) {
        return Optional.ofNullable(presets.get(Objects.requireNonNull(id, "id")));
    }

    public BlockMenu openOrCreate(UUID backpackId, SlimefunItemId itemId) {
        Objects.requireNonNull(backpackId, "backpackId");
        Objects.requireNonNull(itemId, "itemId");
        BlockMenu existing = menus.get(backpackId);
        if (existing != null) {
            return existing;
        }
        BlockMenuPreset preset = presets.get(itemId);
        if (preset == null) {
            throw new IllegalArgumentException("Not a backpack: " + itemId);
        }
        BlockMenu menu = new BlockMenu(preset);
        menus.put(backpackId, menu);
        return menu;
    }

    public Optional<BlockMenu> get(UUID backpackId) {
        return Optional.ofNullable(menus.get(Objects.requireNonNull(backpackId, "backpackId")));
    }

    public int liveCount() {
        return menus.size();
    }

    public void clear() {
        menus.clear();
    }

    private static BlockMenuPreset buildPreset(BackpackSpec spec) {
        BlockMenuPreset.Builder builder = BlockMenuPreset.builder(spec.id())
                .title(title(spec.id().path()))
                .size(spec.size());
        for (int i = 0; i < spec.size(); i++) {
            builder.slot(i, MenuSlotRole.BOTH);
        }
        return builder.build();
    }

    private static String title(String path) {
        String[] parts = path.split("_");
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            if (part.isEmpty()) {
                continue;
            }
            if (!sb.isEmpty()) {
                sb.append(' ');
            }
            sb.append(Character.toUpperCase(part.charAt(0)));
            if (part.length() > 1) {
                sb.append(part.substring(1));
            }
        }
        return sb.toString();
    }
}
