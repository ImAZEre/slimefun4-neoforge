package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntUnaryOperator;

import net.minecraft.world.entity.player.Player;

import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Non-combat talisman activation (block break / harvest / enchant / sprint / XP).
 */
public final class TalismanProc {
    public record Activation(
            SlimefunItemId talismanId, boolean consumable, List<TalismanEffect> effects) {}

    private TalismanProc() {}

    public static Optional<Activation> tryActivate(
            TalismanSpec.Trigger trigger,
            Collection<SlimefunItemId> carriedTalismanIds,
            IntUnaryOperator rollChance) {
        return tryActivate(trigger, carriedTalismanIds, null, rollChance);
    }

    public static Optional<Activation> tryActivate(
            TalismanSpec.Trigger trigger,
            Collection<SlimefunItemId> carriedTalismanIds,
            Player player,
            IntUnaryOperator rollChance) {
        Objects.requireNonNull(trigger, "trigger");
        Objects.requireNonNull(carriedTalismanIds, "carriedTalismanIds");
        Objects.requireNonNull(rollChance, "rollChance");

        for (SlimefunItemId id : carriedTalismanIds) {
            Optional<TalismanSpec> spec = TalismanSpec.get(id);
            if (spec.isEmpty() || !spec.get().hasTrigger(trigger)) {
                continue;
            }
            TalismanSpec talisman = spec.get();
            if (player != null && !TalismanCombat.canEffectsBeApplied(player, talisman.effects())) {
                continue;
            }
            int roll = rollChance.applyAsInt(100);
            if (roll < 0 || roll >= 100) {
                throw new IllegalArgumentException("roll must be 0..99");
            }
            if (roll > talisman.chance()) {
                continue;
            }
            return Optional.of(
                    new Activation(talisman.id(), talisman.consumable(), talisman.effects()));
        }
        return Optional.empty();
    }

    public static Optional<Activation> tryActivate(
            TalismanSpec.Trigger trigger, Collection<SlimefunItemId> carriedTalismanIds) {
        return tryActivate(
                trigger, carriedTalismanIds, bound -> ThreadLocalRandom.current().nextInt(bound));
    }

    public static Optional<Activation> tryActivate(
            TalismanSpec.Trigger trigger, Collection<SlimefunItemId> carriedTalismanIds, Player player) {
        return tryActivate(
                trigger,
                carriedTalismanIds,
                player,
                bound -> ThreadLocalRandom.current().nextInt(bound));
    }
}
