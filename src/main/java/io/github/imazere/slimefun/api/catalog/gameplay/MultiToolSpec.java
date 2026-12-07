package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import io.github.imazere.slimefun.api.item.RechargeableItems;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Upstream multi-tool modes and per-use charge cost.
 */
public final class MultiToolSpec {
    public enum Mode {
        PICKAXE,
        AXE,
        SHOVEL,
        SHEARS,
        HOE;

        public Mode next() {
            Mode[] values = values();
            return values[(ordinal() + 1) % values.length];
        }

        public static Mode fromToken(String token) {
            if (token == null || token.isBlank()) {
                return PICKAXE;
            }
            try {
                return Mode.valueOf(token.trim().toUpperCase());
            } catch (IllegalArgumentException ignored) {
                return PICKAXE;
            }
        }
    }

    /** Upstream {@code MultiTool} energy cost per successful dig/interact. */
    public static final float USE_COST = 0.3f;

    private static final Map<SlimefunItemId, MultiToolSpec> BY_ID = new LinkedHashMap<>();

    static {
        for (Map.Entry<SlimefunItemId, Float> entry : RechargeableItems.all().entrySet()) {
            String path = entry.getKey().path();
            if (path.endsWith("_multi_tool")) {
                BY_ID.put(entry.getKey(), new MultiToolSpec(entry.getKey(), entry.getValue()));
            }
        }
    }

    private final SlimefunItemId id;
    private final float capacity;

    public MultiToolSpec(SlimefunItemId id, float capacity) {
        this.id = Objects.requireNonNull(id, "id");
        if (capacity <= 0f) {
            throw new IllegalArgumentException("capacity must be > 0");
        }
        this.capacity = capacity;
    }

    public SlimefunItemId id() {
        return id;
    }

    public float capacity() {
        return capacity;
    }

    public static Optional<MultiToolSpec> get(SlimefunItemId id) {
        return Optional.ofNullable(BY_ID.get(Objects.requireNonNull(id, "id")));
    }

    public static boolean isMultiTool(SlimefunItemId id) {
        return BY_ID.containsKey(Objects.requireNonNull(id, "id"));
    }

    public static Map<SlimefunItemId, MultiToolSpec> all() {
        return Collections.unmodifiableMap(BY_ID);
    }
}
