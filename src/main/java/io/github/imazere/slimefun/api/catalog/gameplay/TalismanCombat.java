package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntUnaryOperator;
import java.util.stream.Collectors;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;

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

    /** Upstream {@code TalismanListener.onDamageGet} order; each cause triggers independently. */
    private static final Map<DamageType, List<String>> ORDER_BY_DAMAGE_TYPE = Map.of(
            DamageType.LAVA, List.of("lava_talisman"),
            DamageType.DROWNING, List.of("water_talisman"),
            DamageType.FALL, List.of("angel_talisman"),
            DamageType.FIRE, List.of("fire_talisman"),
            DamageType.ENTITY_ATTACK, List.of("knight_talisman", "warrior_talisman"),
            DamageType.PROJECTILE, List.of("whirlwind_talisman"));

    private TalismanCombat() {}

    /**
     * Tries every talisman registered for {@code context.type()} in upstream order. Each successful
     * proc rolls and applies independently (knight and warrior both attempt on entity attack).
     */
    public static List<Activation> tryActivateAll(
            DamageContext context,
            Collection<SlimefunItemId> carriedTalismanIds,
            Player targetPlayer,
            boolean targetIsPlayer,
            boolean attackerIsPlayer,
            IntUnaryOperator rollChance) {
        Objects.requireNonNull(context, "context");
        Objects.requireNonNull(carriedTalismanIds, "carriedTalismanIds");
        Objects.requireNonNull(rollChance, "rollChance");
        List<String> order = ORDER_BY_DAMAGE_TYPE.get(context.type());
        if (order == null || order.isEmpty()) {
            return List.of();
        }
        Set<String> carriedPaths =
                carriedTalismanIds.stream().map(SlimefunItemId::path).collect(Collectors.toSet());
        List<Activation> activations = new ArrayList<>();
        for (String path : order) {
            if (!carriedPaths.contains(path)) {
                continue;
            }
            SlimefunItemId id = SlimefunItemId.parse("slimefun:" + path);
            tryActivateSingle(
                            context,
                            id,
                            targetPlayer,
                            targetIsPlayer,
                            attackerIsPlayer,
                            rollChance)
                    .ifPresent(activations::add);
        }
        return activations;
    }

    public static Optional<Activation> tryActivate(
            DamageContext context,
            Collection<SlimefunItemId> carriedTalismanIds,
            boolean targetIsPlayer,
            boolean attackerIsPlayer,
            IntUnaryOperator rollChance) {
        List<Activation> all = tryActivateAll(
                context,
                carriedTalismanIds,
                null,
                targetIsPlayer,
                attackerIsPlayer,
                rollChance);
        return all.isEmpty() ? Optional.empty() : Optional.of(all.getFirst());
    }

    private static Optional<Activation> tryActivateSingle(
            DamageContext context,
            SlimefunItemId id,
            Player targetPlayer,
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
        if (targetPlayer != null && !canEffectsBeApplied(targetPlayer, talisman.effects())) {
            return Optional.empty();
        }
        int roll = rollChance.applyAsInt(100);
        if (roll < 0 || roll >= 100) {
            throw new IllegalArgumentException("roll must be 0..99");
        }
        if (roll > talisman.chance()) {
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

    static boolean canEffectsBeApplied(Player player, List<TalismanEffect> effects) {
        for (TalismanEffect effect : effects) {
            Optional<Holder.Reference<MobEffect>> holder =
                    BuiltInRegistries.MOB_EFFECT.get(Identifier.parse(effect.effectId()));
            if (holder.isEmpty()) {
                continue;
            }
            if (player.hasEffect(holder.get())) {
                return false;
            }
        }
        return true;
    }

    public static List<Activation> tryActivateAll(
            DamageContext context,
            Collection<SlimefunItemId> carriedTalismanIds,
            Player targetPlayer,
            boolean targetIsPlayer,
            boolean attackerIsPlayer) {
        return tryActivateAll(
                context,
                carriedTalismanIds,
                targetPlayer,
                targetIsPlayer,
                attackerIsPlayer,
                bound -> ThreadLocalRandom.current().nextInt(bound));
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