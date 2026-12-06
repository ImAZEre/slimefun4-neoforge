package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.StringJoiner;
import java.util.UUID;

import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.inventory.BlockMenuPreset;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.inventory.MenuSlotRole;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.persistence.NamedWorldStorage;
import io.github.imazere.slimefun.api.persistence.PersistedPayload;
import io.github.imazere.slimefun.api.persistence.WorldPersistenceHooks;

/**
 * Live portable backpack inventories keyed by backpack instance UUID (upstream PlayerBackpack).
 *
 * <p>Contents live in-memory and can snapshot to {@link WorldPersistenceHooks} under
 * {@code backpack:&lt;uuid&gt;} (also via {@link NamedWorldStorage}).
 */
public final class BackpackInventoryStore {
    public static final String PERSIST_PREFIX = "backpack:";

    private final Map<UUID, BlockMenu> menus = new LinkedHashMap<>();
    private final Map<SlimefunItemId, BlockMenuPreset> presets = new LinkedHashMap<>();
    private WorldPersistenceHooks persistence;

    public BackpackInventoryStore() {
        for (BackpackSpec spec : BackpackSpec.all().values()) {
            presets.put(spec.id(), buildPreset(spec));
        }
    }

    public void bindPersistence(WorldPersistenceHooks hooks) {
        this.persistence = Objects.requireNonNull(hooks, "hooks");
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
        if (persistence != null) {
            loadSnapshot(backpackId, menu);
        }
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

    /** Serializes a live menu (or no-op when unbound / missing). */
    public void save(UUID backpackId) {
        Objects.requireNonNull(backpackId, "backpackId");
        if (persistence == null) {
            return;
        }
        BlockMenu menu = menus.get(backpackId);
        if (menu == null) {
            return;
        }
        persistence.save(PERSIST_PREFIX + backpackId, PersistedPayload.ofCurrent(serialize(menu)));
    }

    public void saveAll() {
        if (persistence == null) {
            return;
        }
        for (UUID id : menus.keySet()) {
            save(id);
        }
    }

    public static String serialize(BlockMenu menu) {
        Objects.requireNonNull(menu, "menu");
        StringJoiner joiner = new StringJoiner(";");
        for (int i = 0; i < menu.size(); i++) {
            LogicalItemStack stack = menu.get(i);
            if (stack.isEmpty()) {
                continue;
            }
            String id = stack.slimefunId()
                    .map(SlimefunItemId::toString)
                    .or(() -> stack.vanillaItemId())
                    .orElse("unknown");
            String entry = i + "=" + id + "x" + stack.count();
            if (stack.itemCharge().isPresent()) {
                entry += "@" + stack.itemCharge().getAsDouble();
            }
            joiner.add(entry);
        }
        return joiner.toString();
    }

    public static void deserializeInto(BlockMenu menu, String data) {
        Objects.requireNonNull(menu, "menu");
        Objects.requireNonNull(data, "data");
        menu.clearAll();
        if (data.isBlank()) {
            return;
        }
        for (String part : data.split(";")) {
            if (part.isBlank()) {
                continue;
            }
            int eq = part.indexOf('=');
            if (eq <= 0) {
                continue;
            }
            int slot = Integer.parseInt(part.substring(0, eq));
            String body = part.substring(eq + 1);
            float charge = -1f;
            int at = body.lastIndexOf('@');
            if (at > 0) {
                try {
                    charge = Float.parseFloat(body.substring(at + 1));
                    body = body.substring(0, at);
                } catch (NumberFormatException ignored) {
                    // Keep body as-is.
                }
            }
            int x = body.lastIndexOf('x');
            if (x <= 0) {
                continue;
            }
            String id = body.substring(0, x);
            int count = Integer.parseInt(body.substring(x + 1));
            LogicalItemStack stack;
            if (id.contains(":")) {
                if (id.startsWith("slimefun:")) {
                    stack = LogicalItemStack.ofSlimefun(SlimefunItemId.parse(id), count);
                } else {
                    stack = LogicalItemStack.ofVanilla(id, count);
                }
            } else {
                stack = LogicalItemStack.ofSlimefun(new SlimefunItemId("slimefun", id), count);
            }
            if (charge >= 0f) {
                stack = stack.withCharge(charge);
            }
            if (slot >= 0 && slot < menu.size()) {
                menu.set(slot, stack);
            }
        }
    }

    private void loadSnapshot(UUID backpackId, BlockMenu menu) {
        persistence
                .load(PERSIST_PREFIX + backpackId)
                .map(PersistedPayload::data)
                .ifPresent(data -> deserializeInto(menu, data));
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
