package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Observable player effects for logical consumable / tool proofs. */
public final class PlayerEffectProofState {
    private static final Map<UUID, Integer> HEAL_APPLIED = new ConcurrentHashMap<>();

    private PlayerEffectProofState() {}

    public static void recordHeal(UUID player, int amount) {
        HEAL_APPLIED.put(player, amount);
    }

    public static boolean hadHeal(UUID player) {
        Integer amount = HEAL_APPLIED.remove(player);
        return amount != null && amount > 0;
    }

    public static void clearForTests() {
        HEAL_APPLIED.clear();
    }
}