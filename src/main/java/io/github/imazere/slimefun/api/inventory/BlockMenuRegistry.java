package io.github.imazere.slimefun.api.inventory;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.machine.MachineLocation;

/**
 * Registers {@link BlockMenuPreset}s and tracks live {@link BlockMenu}s by world location.
 */
public final class BlockMenuRegistry {
    private final Map<SlimefunItemId, BlockMenuPreset> presets = new LinkedHashMap<>();
    private final Map<SlimefunItemId, MachineMenuHook> hooks = new LinkedHashMap<>();
    private final Map<MachineLocation, BlockMenu> openMenus = new LinkedHashMap<>();

    public synchronized BlockMenuPreset registerPreset(BlockMenuPreset preset) {
        Objects.requireNonNull(preset, "preset");
        SlimefunItemId id = preset.itemId();
        if (presets.containsKey(id)) {
            throw new IllegalStateException("Menu preset already registered: " + id);
        }
        presets.put(id, preset);
        return preset;
    }

    public synchronized Optional<BlockMenuPreset> getPreset(SlimefunItemId id) {
        return Optional.ofNullable(presets.get(Objects.requireNonNull(id, "id")));
    }

    public synchronized boolean hasPreset(SlimefunItemId id) {
        return presets.containsKey(Objects.requireNonNull(id, "id"));
    }

    public synchronized void registerHook(SlimefunItemId id, MachineMenuHook hook) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(hook, "hook");
        if (hooks.containsKey(id)) {
            throw new IllegalStateException("Menu hook already registered: " + id);
        }
        hooks.put(id, hook);
    }

    public synchronized Optional<MachineMenuHook> hook(SlimefunItemId id) {
        return Optional.ofNullable(hooks.get(Objects.requireNonNull(id, "id")));
    }

    /**
     * Creates (or returns) the live menu for a placed machine.
     */
    public synchronized BlockMenu create(MachineLocation location, SlimefunItemId itemId) {
        Objects.requireNonNull(location, "location");
        Objects.requireNonNull(itemId, "itemId");
        BlockMenu existing = openMenus.get(location);
        if (existing != null) {
            return existing;
        }
        BlockMenuPreset preset = presets.get(itemId);
        if (preset == null) {
            throw new IllegalArgumentException("No menu preset for " + itemId);
        }
        BlockMenu menu = new BlockMenu(preset);
        openMenus.put(location, menu);
        return menu;
    }

    public synchronized Optional<BlockMenu> get(MachineLocation location) {
        return Optional.ofNullable(openMenus.get(Objects.requireNonNull(location, "location")));
    }

    public synchronized boolean remove(MachineLocation location) {
        return openMenus.remove(Objects.requireNonNull(location, "location")) != null;
    }

    public synchronized Collection<BlockMenuPreset> presets() {
        return Collections.unmodifiableCollection(presets.values());
    }

    public synchronized int presetCount() {
        return presets.size();
    }

    public synchronized int liveMenuCount() {
        return openMenus.size();
    }

    public synchronized void clearLiveMenus() {
        openMenus.clear();
    }
}
