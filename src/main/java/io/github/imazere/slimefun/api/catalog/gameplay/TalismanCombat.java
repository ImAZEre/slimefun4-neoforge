package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntUnaryOperator;

import io.github.imazere.slimefun.api.combat.DamageContext;
import io.github.imazere.slimefun.api.combat.DamageType;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Applies combat talisman procs against a {@link DamageContext} when the player inventory
 * contains a matching talisman id (upstream {@code Talisman.trigger}).
 */
public final class TalismanCombat {
    public record Activation(
            SlimefunItemId talismanId,
            boolean canceled,
            boolean consumable,
            List<TalismanEffect> effects) {}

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

        for (SlimefunItemId id : carriedTalismanIds) {
            Optional<TalismanSpec> spec = TalismanSpec.get(id);
            if (spec.isEmpty()) {
                continue;
            }
            TalismanSpec talisman = spec.get();
            if (!talisman.matches(type, targetIsPlayer, attackerIsPlayer)) {
                continue;
            }
            int roll = rollChance.applyAsInt(100);
            if (roll < 0 || roll >= 100) {
                throw new IllegalArgumentException("roll must be 0..99");
            }
            if (roll >= talisman.chance()) {
                continue;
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
        return Optional.empty();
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
