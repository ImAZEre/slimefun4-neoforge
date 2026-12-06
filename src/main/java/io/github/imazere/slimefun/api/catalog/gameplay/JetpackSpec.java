package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Upstream jetpack thrust / capacity from {@code SlimefunItemSetup} / wiki Jetpacks page.
 */
public final class JetpackSpec {
    /** Upstream {@code JetpackTask.COST} per thrust tick. */
    public static final float THRUST_COST = 0.08f;

    private static final Map<SlimefunItemId, JetpackSpec> BY_ID = new LinkedHashMap<>();

    static {
        register("duralumin_jetpack", 0.35, 20f);
        register("solder_jetpack", 0.40, 30f);
        register("billon_jetpack", 0.45, 45f);
        register("steel_jetpack", 0.50, 60f);
        register("damascus_steel_jetpack", 0.55, 75f);
        register("reinforced_alloy_jetpack", 0.60, 100f);
        register("carbonado_jetpack", 0.70, 150f);
        register("armored_jetpack", 0.50, 50f);
    }

    private final SlimefunItemId id;
    private final double thrust;
    private final float capacity;

    public JetpackSpec(SlimefunItemId id, double thrust, float capacity) {
        this.id = Objects.requireNonNull(id, "id");
        if (thrust <= 0) {
            throw new IllegalArgumentException("thrust must be > 0");
        }
        if (capacity <= 0f) {
            throw new IllegalArgumentException("capacity must be > 0");
        }
        this.thrust = thrust;
        this.capacity = capacity;
    }

    public SlimefunItemId id() {
        return id;
    }

    public double thrust() {
        return thrust;
    }

    public float capacity() {
        return capacity;
    }

    public static Optional<JetpackSpec> get(SlimefunItemId id) {
        return Optional.ofNullable(BY_ID.get(Objects.requireNonNull(id, "id")));
    }

    public static boolean isJetpack(SlimefunItemId id) {
        return BY_ID.containsKey(Objects.requireNonNull(id, "id"));
    }

    public static Map<SlimefunItemId, JetpackSpec> all() {
        return Collections.unmodifiableMap(BY_ID);
    }

    private static void register(String path, double thrust, float capacity) {
        SlimefunItemId id = new SlimefunItemId("slimefun", path);
        BY_ID.put(id, new JetpackSpec(id, thrust, capacity));
    }
}
