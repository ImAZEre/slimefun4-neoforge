package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Upstream jet boots speed / capacity from {@code SlimefunItemSetup} / {@code JetBoots}.
 */
public final class JetBootsSpec {
    /** Upstream {@code JetBootsTask.COST} per thrust tick. */
    public static final float THRUST_COST = 0.075f;

    private static final Map<SlimefunItemId, JetBootsSpec> BY_ID = new LinkedHashMap<>();

    static {
        register("duralumin_jetboots", 0.35, 20f);
        register("solder_jetboots", 0.40, 30f);
        register("billon_jetboots", 0.45, 40f);
        register("steel_jetboots", 0.50, 50f);
        register("damascus_steel_jetboots", 0.55, 75f);
        register("reinforced_alloy_jetboots", 0.60, 100f);
        register("carbonado_jetboots", 0.70, 125f);
        register("armored_jetboots", 0.45, 50f);
    }

    private final SlimefunItemId id;
    private final double speed;
    private final float capacity;

    public JetBootsSpec(SlimefunItemId id, double speed, float capacity) {
        this.id = Objects.requireNonNull(id, "id");
        if (speed <= 0) {
            throw new IllegalArgumentException("speed must be > 0");
        }
        if (capacity <= 0f) {
            throw new IllegalArgumentException("capacity must be > 0");
        }
        this.speed = speed;
        this.capacity = capacity;
    }

    public SlimefunItemId id() {
        return id;
    }

    public double speed() {
        return speed;
    }

    public float capacity() {
        return capacity;
    }

    public static Optional<JetBootsSpec> get(SlimefunItemId id) {
        return Optional.ofNullable(BY_ID.get(Objects.requireNonNull(id, "id")));
    }

    public static boolean isJetBoots(SlimefunItemId id) {
        return BY_ID.containsKey(Objects.requireNonNull(id, "id"));
    }

    public static Map<SlimefunItemId, JetBootsSpec> all() {
        return Collections.unmodifiableMap(BY_ID);
    }

    private static void register(String path, double speed, float capacity) {
        SlimefunItemId id = new SlimefunItemId("slimefun", path);
        BY_ID.put(id, new JetBootsSpec(id, speed, capacity));
    }
}
