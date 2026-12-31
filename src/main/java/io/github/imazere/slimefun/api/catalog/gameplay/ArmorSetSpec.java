package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Slimefun armor piece metadata (slot + damage mitigation). Effects are applied in
 * {@link ArmorSetCombat} via the NeoForge combat bridge.
 */
public final class ArmorSetSpec {
    public enum Slot {
        HEAD,
        CHEST,
        LEGS,
        FEET
    }

    private static final Map<SlimefunItemId, ArmorSetSpec> BY_ID = new LinkedHashMap<>();
    private static volatile boolean catalogScanDone;

    private final SlimefunItemId id;
    private final Slot slot;
    private final String setKey;
    private final float damageReduction;

    private ArmorSetSpec(SlimefunItemId id, Slot slot, String setKey, float damageReduction) {
        this.id = id;
        this.slot = slot;
        this.setKey = setKey;
        this.damageReduction = Math.max(0f, damageReduction);
    }

    public SlimefunItemId id() {
        return id;
    }

    public Slot slot() {
        return slot;
    }

    public String setKey() {
        return setKey;
    }

    public float damageReduction() {
        return damageReduction;
    }

    public static Optional<ArmorSetSpec> get(SlimefunItemId id) {
        return Optional.ofNullable(BY_ID.get(id));
    }

    public static Map<SlimefunItemId, ArmorSetSpec> all() {
        return Collections.unmodifiableMap(BY_ID);
    }

    public static Set<SlimefunItemId> effectProofIds(SlimefunApi api) {
        ArmorSetBindings.register(api);
        ensureCatalogArmor(api);
        return Set.copyOf(BY_ID.keySet());
    }

    static void ensureCatalogArmor(SlimefunApi api) {
        if (catalogScanDone) {
            return;
        }
        synchronized (ArmorSetSpec.class) {
            if (catalogScanDone) {
                return;
            }
            for (var entry : api.catalog().entries()) {
                SlimefunItemId id = entry.id();
                if (!"slimefun".equals(id.namespace())) {
                    continue;
                }
                String path = id.path();
                slotForPath(path).ifPresent(slot -> {
                    if (!BY_ID.containsKey(id)) {
                        String setKey = setKeyFromPath(path);
                        float reduction = reductionForSet(setKey, slot);
                        BY_ID.put(id, new ArmorSetSpec(id, slot, setKey, reduction));
                    }
                });
            }
            catalogScanDone = true;
        }
    }

    private static Optional<Slot> slotForPath(String path) {
        if (path.endsWith("_helmet")
                || path.equals("scuba_helmet")
                || path.equals("solar_helmet")
                || path.equals("night_vision_goggles")
                || path.equals("elytra_cap")) {
            return Optional.of(Slot.HEAD);
        }
        if (path.endsWith("_chestplate")
                || path.equals("bee_wings")
                || path.equals("hazmat_chestplate")
                || path.equals("infused_elytra")
                || path.equals("soulbound_elytra")
                || path.equals("parachute")) {
            return Optional.of(Slot.CHEST);
        }
        if (path.endsWith("_leggings") || path.equals("hazmat_leggings")) {
            return Optional.of(Slot.LEGS);
        }
        if (path.endsWith("_boots")
                || path.equals("farmer_shoes")
                || path.equals("rubber_boots")
                || path.equals("boots_of_the_stomper")) {
            return Optional.of(Slot.FEET);
        }
        return Optional.empty();
    }

    private static String setKeyFromPath(String path) {
        if (path.endsWith("_helmet")) {
            return path.substring(0, path.length() - "_helmet".length());
        }
        if (path.endsWith("_chestplate")) {
            return path.substring(0, path.length() - "_chestplate".length());
        }
        if (path.endsWith("_leggings")) {
            return path.substring(0, path.length() - "_leggings".length());
        }
        if (path.endsWith("_boots")) {
            return path.substring(0, path.length() - "_boots".length());
        }
        return path;
    }

    private static float reductionForSet(String setKey, Slot slot) {
        float tier = switch (setKey) {
            case "reinforced_alloy", "slime_steel", "carbonado" -> 0.14f;
            case "damascus_steel", "ender", "gold_12k" -> 0.12f;
            case "gilded_iron", "slime", "rainbow", "glowstone" -> 0.08f;
            case "cactus", "bee", "chain", "gold_6k", "gold_8k" -> 0.06f;
            case "soulbound", "hazmat", "scuba", "solar" -> 0.10f;
            default -> 0.07f;
        };
        return tier
                * switch (slot) {
                    case CHEST -> 1.4f;
                    case LEGS -> 1.2f;
                    case HEAD, FEET -> 1.0f;
                };
    }
}