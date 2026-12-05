package io.github.imazere.slimefun.api.inventory;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Declares a machine GUI layout (Bukkit {@code BlockMenuPreset} counterpart).
 *
 * <p>Slot count must be a multiple of 9 between 9 and 54 so it can open as a vanilla chest menu.
 */
public final class BlockMenuPreset {
    private final SlimefunItemId itemId;
    private final String title;
    private final int size;
    private final Map<Integer, MenuSlotSpec> slots;

    private BlockMenuPreset(
            SlimefunItemId itemId, String title, int size, Map<Integer, MenuSlotSpec> slots) {
        this.itemId = itemId;
        this.title = title;
        this.size = size;
        this.slots = slots;
    }

    public static Builder builder(SlimefunItemId itemId) {
        return new Builder(itemId);
    }

    public SlimefunItemId itemId() {
        return itemId;
    }

    public String title() {
        return title;
    }

    public int size() {
        return size;
    }

    public int rows() {
        return size / 9;
    }

    public Optional<MenuSlotSpec> slot(int index) {
        return Optional.ofNullable(slots.get(index));
    }

    public Collection<MenuSlotSpec> slots() {
        return Collections.unmodifiableCollection(slots.values());
    }

    public boolean hasSlot(int index) {
        return slots.containsKey(index);
    }

    public static final class Builder {
        private final SlimefunItemId itemId;
        private String title;
        private int size = 27;
        private final Map<Integer, MenuSlotSpec> slots = new LinkedHashMap<>();

        private Builder(SlimefunItemId itemId) {
            this.itemId = Objects.requireNonNull(itemId, "itemId");
            this.title = itemId.path();
        }

        public Builder title(String title) {
            this.title = Objects.requireNonNull(title, "title");
            if (title.isBlank()) {
                throw new IllegalArgumentException("title must not be blank");
            }
            return this;
        }

        public Builder size(int size) {
            if (size < 9 || size > 54 || size % 9 != 0) {
                throw new IllegalArgumentException("size must be 9..54 and a multiple of 9");
            }
            this.size = size;
            return this;
        }

        public Builder rows(int rows) {
            return size(rows * 9);
        }

        public Builder slot(int index, MenuSlotRole role) {
            MenuSlotSpec spec = new MenuSlotSpec(index, role);
            if (slots.containsKey(index)) {
                throw new IllegalStateException("Duplicate slot index " + index);
            }
            slots.put(index, spec);
            return this;
        }

        public Builder inputSlots(int... indices) {
            for (int index : indices) {
                slot(index, MenuSlotRole.INPUT);
            }
            return this;
        }

        public Builder outputSlots(int... indices) {
            for (int index : indices) {
                slot(index, MenuSlotRole.OUTPUT);
            }
            return this;
        }

        public BlockMenuPreset build() {
            for (Integer index : slots.keySet()) {
                if (index >= size) {
                    throw new IllegalStateException(
                            "Slot " + index + " is outside menu size " + size);
                }
            }
            // Unspecified slots default to BOTH so chest-like menus work out of the box.
            Map<Integer, MenuSlotSpec> resolved = new LinkedHashMap<>(slots);
            for (int i = 0; i < size; i++) {
                resolved.putIfAbsent(i, new MenuSlotSpec(i, MenuSlotRole.BOTH));
            }
            return new BlockMenuPreset(itemId, title, size, Map.copyOf(resolved));
        }
    }
}
