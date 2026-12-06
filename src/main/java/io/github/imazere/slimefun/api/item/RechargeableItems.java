package io.github.imazere.slimefun.api.item;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalDouble;

import io.github.imazere.slimefun.api.catalog.gameplay.JetBootsSpec;
import io.github.imazere.slimefun.api.catalog.gameplay.JetpackSpec;

/**
 * Upstream {@code Rechargeable} capacity table (jetpacks, jet boots, multi-tools).
 */
public final class RechargeableItems {
    private static final Map<SlimefunItemId, Float> CAPACITIES = new LinkedHashMap<>();

    static {
        for (JetpackSpec spec : JetpackSpec.all().values()) {
            CAPACITIES.put(spec.id(), spec.capacity());
        }
        for (JetBootsSpec spec : JetBootsSpec.all().values()) {
            CAPACITIES.put(spec.id(), spec.capacity());
        }
        register("duralumin_multi_tool", 20f);
        register("solder_multi_tool", 30f);
        register("billon_multi_tool", 40f);
        register("steel_multi_tool", 50f);
        register("damascus_steel_multi_tool", 60f);
        register("reinforced_alloy_multi_tool", 75f);
        register("carbonado_multi_tool", 100f);
    }

    private RechargeableItems() {}

    public static boolean isRechargeable(SlimefunItemId id) {
        return CAPACITIES.containsKey(Objects.requireNonNull(id, "id"));
    }

    public static OptionalDouble capacity(SlimefunItemId id) {
        Float value = CAPACITIES.get(Objects.requireNonNull(id, "id"));
        return value == null ? OptionalDouble.empty() : OptionalDouble.of(value);
    }

    public static Map<SlimefunItemId, Float> all() {
        return Collections.unmodifiableMap(CAPACITIES);
    }

    private static void register(String path, float capacity) {
        CAPACITIES.put(new SlimefunItemId("slimefun", path), capacity);
    }
}
