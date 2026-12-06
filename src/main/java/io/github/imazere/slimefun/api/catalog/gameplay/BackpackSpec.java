package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Upstream backpack sizes from {@code SlimefunItemSetup} ({@code SlimefunBackpack} ctor).
 */
public final class BackpackSpec {
    private static final Map<SlimefunItemId, BackpackSpec> BY_ID = new LinkedHashMap<>();

    static {
        register("small_backpack", 9);
        register("medium_backpack", 18);
        register("large_backpack", 27);
        register("woven_backpack", 36);
        register("gilded_backpack", 45);
        register("radiant_backpack", 54);
        register("bound_backpack", 36);
        register("restored_backpack", 54);
    }

    private final SlimefunItemId id;
    private final int size;

    public BackpackSpec(SlimefunItemId id, int size) {
        this.id = Objects.requireNonNull(id, "id");
        if (size < 9 || size > 54 || size % 9 != 0) {
            throw new IllegalArgumentException("size must be 9..54 and a multiple of 9");
        }
        this.size = size;
    }

    public SlimefunItemId id() {
        return id;
    }

    public int size() {
        return size;
    }

    public int rows() {
        return size / 9;
    }

    public static Optional<BackpackSpec> get(SlimefunItemId id) {
        return Optional.ofNullable(BY_ID.get(Objects.requireNonNull(id, "id")));
    }

    public static boolean isBackpack(SlimefunItemId id) {
        return BY_ID.containsKey(Objects.requireNonNull(id, "id"));
    }

    public static Map<SlimefunItemId, BackpackSpec> all() {
        return Collections.unmodifiableMap(BY_ID);
    }

    private static void register(String path, int size) {
        SlimefunItemId id = new SlimefunItemId("slimefun", path);
        BY_ID.put(id, new BackpackSpec(id, size));
    }
}
