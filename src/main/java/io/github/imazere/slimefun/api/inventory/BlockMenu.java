package io.github.imazere.slimefun.api.inventory;

import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;

/**
 * Runtime menu inventory for one placed machine (logical slots).
 */
public final class BlockMenu {
    private final BlockMenuPreset preset;
    private final LogicalItemStack[] contents;

    public BlockMenu(BlockMenuPreset preset) {
        this.preset = Objects.requireNonNull(preset, "preset");
        this.contents = new LogicalItemStack[preset.size()];
        Arrays.fill(contents, LogicalItemStack.EMPTY);
    }

    public BlockMenuPreset preset() {
        return preset;
    }

    public int size() {
        return contents.length;
    }

    public LogicalItemStack get(int slot) {
        checkSlot(slot);
        return contents[slot];
    }

    public void set(int slot, LogicalItemStack stack) {
        checkSlot(slot);
        MenuSlotSpec spec = preset.slot(slot).orElseThrow();
        if (spec.isDecoration() && stack != null && !stack.isEmpty()) {
            throw new IllegalArgumentException("Cannot place items in decoration slot " + slot);
        }
        contents[slot] = stack == null || stack.isEmpty() ? LogicalItemStack.EMPTY : stack;
    }

    public void clear(int slot) {
        set(slot, LogicalItemStack.EMPTY);
    }

    public void clearAll() {
        Arrays.fill(contents, LogicalItemStack.EMPTY);
    }

    /**
     * Inserts into the first accepting INPUT/BOTH slot that can merge or is empty.
     *
     * @return leftover count that did not fit
     */
    public int insert(LogicalItemStack stack) {
        return mergeInto(stack, true, false);
    }

    /**
     * Pushes into the first OUTPUT/BOTH slot that can merge or is empty (upstream
     * {@code BlockMenu#pushItem} for android fish loot / liquid fuel buckets).
     *
     * @return leftover count that did not fit
     */
    public int pushOutput(LogicalItemStack stack) {
        return mergeInto(stack, false, true);
    }

    private int mergeInto(LogicalItemStack stack, boolean allowInput, boolean allowOutput) {
        Objects.requireNonNull(stack, "stack");
        if (stack.isEmpty()) {
            return 0;
        }
        int remaining = stack.count();
        // Prefer explicit OUTPUT slots when pushing outputs so loot doesn't land in default BOTH filler.
        if (allowOutput && !allowInput) {
            remaining = mergePass(stack, remaining, MenuSlotRole.OUTPUT);
            if (remaining > 0) {
                remaining = mergePass(stack, remaining, MenuSlotRole.BOTH);
            }
            return remaining;
        }
        return mergePass(stack, remaining, null);
    }

    /**
     * @param onlyRole when non-null, only touch slots of that role; when null, use INPUT/BOTH insert
     *     rules
     */
    private int mergePass(LogicalItemStack stack, int remaining, MenuSlotRole onlyRole) {
        for (int i = 0; i < contents.length && remaining > 0; i++) {
            MenuSlotSpec spec = preset.slot(i).orElseThrow();
            if (onlyRole != null) {
                if (spec.role() != onlyRole) {
                    continue;
                }
            } else if (!spec.allowsInsert()) {
                continue;
            }
            LogicalItemStack current = contents[i];
            if (current.isEmpty()) {
                contents[i] = stack.withCount(remaining);
                remaining = 0;
                break;
            }
            if (!current.sameItem(stack)) {
                continue;
            }
            int max = 64;
            int space = max - current.count();
            if (space <= 0) {
                continue;
            }
            int moved = Math.min(space, remaining);
            contents[i] = current.withCount(current.count() + moved);
            remaining -= moved;
        }
        return remaining;
    }

    /**
     * Extracts up to {@code amount} from the first OUTPUT/BOTH slot matching {@code filter}.
     */
    public LogicalItemStack extract(LogicalItemStack filter, int amount) {
        Objects.requireNonNull(filter, "filter");
        if (amount <= 0 || filter.isEmpty()) {
            return LogicalItemStack.EMPTY;
        }
        for (int i = 0; i < contents.length; i++) {
            MenuSlotSpec spec = preset.slot(i).orElseThrow();
            if (!spec.allowsExtract()) {
                continue;
            }
            LogicalItemStack current = contents[i];
            if (current.isEmpty() || !current.sameItem(filter)) {
                continue;
            }
            int taken = Math.min(amount, current.count());
            int left = current.count() - taken;
            contents[i] = left == 0 ? LogicalItemStack.EMPTY : current.withCount(left);
            return filter.withCount(taken);
        }
        return LogicalItemStack.EMPTY;
    }

    public Optional<LogicalItemStack> findFirst(MenuSlotRole role) {
        Objects.requireNonNull(role, "role");
        for (int i = 0; i < contents.length; i++) {
            if (preset.slot(i).orElseThrow().role() == role && !contents[i].isEmpty()) {
                return Optional.of(contents[i]);
            }
        }
        return Optional.empty();
    }

    private void checkSlot(int slot) {
        if (slot < 0 || slot >= contents.length) {
            throw new IndexOutOfBoundsException("slot " + slot + " not in 0.." + (contents.length - 1));
        }
    }
}
