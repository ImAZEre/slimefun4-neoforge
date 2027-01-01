package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntUnaryOperator;
import java.util.stream.Collectors;

import io.github.imazere.slimefun.api.combat.DamageContext;
import io.github.imazere.slimefun.api.combat.DamageType;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Applies combat talisman procs against a {@link DamageContext} when the player inventory
 * contains a matching talisman id (upstream {@code Talisman.trigger} per cause).
 */
public final class TalismanCombat {
    public record Activation(
            SlimefunItemId talismanId,
            boolean canceled,
            boolean consumable,
            List<TalismanEffect> effects) {}

  /** Upstream {@link io.github.thebusybiscuit.slimefun4.implementation.listeners.TalismanListener} order. */
    private static final Map<DamageType, List<String>> ORDER_BY_DAMAGE_TYPE = Map.of(
            DamageType.LAVA, List.of("lava_talisman"),
            DamageType.DROWNING, List.of("water_talisman"),
            DamageType.FALL, List.of("angel_talisman"),
            DamageType.FIRE, List.of("fire_talisman"),
            DamageType.ENTITY_ATTACK, List.of("knight_talisman", "warrior_talisman"),
            DamageType.PROJECTILE, List.of("whirlwind_talisman"));

    private TalismanCombat() {}

    /**
     * @param carriedTalismanIds Slimefun item ids currently in the defending / attacking player's
     *     inventory (and optionally ender chest for ender variants — caller responsibility)
     * @param targetIsPlayer whether the damage target is a player
     * @param attackerIsPlayer whether the attacker is a player
     * @param rollChance supplies a 0..99 roll; inject for tests
     */
    public static Optional<Activation> tryActivate(
            DamageContext context,
            Collection<SlimefunItemId> carriedTalismanIds,
            boolean targetIsPlayer,
            boolean attackerIsPlayer,
            IntUnaryOperator rollChance) {
        Objects.requireNonNull(context, "context");
        Objects.requireNonNull(carriedTalismanIds, "carriedTalismanIds");
        Objects.requireNonNull(rollChance, "rollChance");
        DamageType type = context.type();
        List<String> order = ORDER_BY_DAMAGE_TYPE.get(type);
        if (order == null || order.isEmpty()) {
            return Optional.empty();
        }
        Set<String> carriedPaths =
                carriedTalismanIds.stream().map(SlimefunItemId::path).collect(Collectors.toSet());
        for (String path : order) {
            if (!carriedPaths.contains(path)) {
                continue;
            }
            SlimefunItemId id = SlimefunItemId.parse("slimefun:" + path);
            Optional<Activation> activation =
                    tryActivateSingle(context, id, targetIsPlayer, attackerIsPlayer, rollChance);
            if (activation.isPresent()) {
                return activation;
            }
        }
        return Optional.empty();
    }

    private static Optional<Activation> tryActivateSingle(
            DamageContext context,
            SlimefunItemId id,
            boolean targetIsPlayer,
            boolean attackerIsPlayer,
            IntUnaryOperator rollChance) {
        Optional<TalismanSpec> spec = TalismanSpec.get(id);
        if (spec.isEmpty()) {
            return Optional.empty();
        }
        TalismanSpec talisman = spec.get();
        if (!talisman.matches(context.type(), targetIsPlayer, attackerIsPlayer)) {
            return Optional.empty();
        }
        int roll = rollChance.applyAsInt(100);
        if (roll < 0 || roll >= 100) {
            throw new IllegalArgumentException("roll must be 0..99");
        }
        if (roll >= talisman.chance()) {
            return Optional.empty();
        }
        if (talisman.cancelEvent()) {
            context.cancel();
        }
        return Optional.of(new Activation(
                talisman.id(),
                talisman.cancelEvent(),
                talisman.consumable(),
                talisman.effects()));
    }

    public static Optional<Activation> tryActivate(
            DamageContext context,
            Collection<SlimefunItemId> carriedTalismanIds,
            boolean targetIsPlayer,
            boolean attackerIsPlayer) {
        return tryActivate(
                context,
                carriedTalismanIds,
                targetIsPlayer,
                attackerIsPlayer,
                bound -> ThreadLocalRandom.current().nextInt(bound));
    }
}