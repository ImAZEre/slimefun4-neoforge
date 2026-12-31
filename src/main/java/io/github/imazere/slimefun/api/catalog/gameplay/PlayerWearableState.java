package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import io.github.imazere.slimefun.api.item.ItemCharge;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

/** Test/logical player wearables and inventory slices for wearable effect proofs. */
public final class PlayerWearableState {
    private static final Map<UUID, Map<SlimefunItemId, ItemCharge>> charges = new ConcurrentHashMap<>();
    private static final Map<UUID, Double> thrustY = new ConcurrentHashMap<>();
    private static final Map<UUID, List<SlimefunItemId>> carriedTalismans = new ConcurrentHashMap<>();

    private PlayerWearableState() {}

    public static void clearForTests() {
        charges.clear();
        thrustY.clear();
        carriedTalismans.clear();
    }

    public static void seedCharge(UUID playerId, SlimefunItemId itemId, float capacity) {
        charges.computeIfAbsent(playerId, k -> new ConcurrentHashMap<>())
                .put(itemId, new ItemCharge(capacity, capacity));
    }

    public static ItemCharge charge(UUID playerId, SlimefunItemId itemId, float capacity) {
        return charges.computeIfAbsent(playerId, k -> new ConcurrentHashMap<>())
                .computeIfAbsent(itemId, id -> new ItemCharge(capacity, capacity));
    }

    public static void writeCharge(UUID playerId, SlimefunItemId itemId, ItemCharge charge) {
        charges.computeIfAbsent(playerId, k -> new ConcurrentHashMap<>()).put(itemId, charge);
    }

    public static void recordThrust(UUID playerId, double y) {
        thrustY.put(playerId, y);
    }

    public static Optional<Double> consumeThrust(UUID playerId) {
        return Optional.ofNullable(thrustY.remove(playerId));
    }

    public static void setCarriedTalismans(UUID playerId, List<SlimefunItemId> ids) {
        carriedTalismans.put(playerId, List.copyOf(ids));
    }

    public static List<SlimefunItemId> carriedTalismans(UUID playerId) {
        return carriedTalismans.getOrDefault(playerId, List.of());
    }
}