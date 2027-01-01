package io.github.imazere.slimefun.api.catalog;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.IntUnaryOperator;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.catalog.gameplay.TalismanCombat;
import io.github.imazere.slimefun.api.catalog.gameplay.TalismanProc;
import io.github.imazere.slimefun.api.catalog.gameplay.TalismanSpec;
import io.github.imazere.slimefun.api.combat.DamageContext;
import io.github.imazere.slimefun.api.combat.DamageType;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Exercises talisman logic the same way {@link io.github.imazere.slimefun.bridge.combat.CombatGameEvents}
 * and {@link io.github.imazere.slimefun.bridge.gadget.TalismanGameEvents} do (direct {@link TalismanCombat}
 * / {@link TalismanProc}, not item-use stubs).
 */
public final class WorldTalismanEffectProof {
    private static final UUID PROOF_TARGET = UUID.fromString("00000000-0000-0000-0000-000000000088");
    private static final UUID PROOF_ATTACKER = UUID.fromString("00000000-0000-0000-0000-000000000089");
    private static volatile Set<SlimefunItemId> cached;

    private WorldTalismanEffectProof() {}

    public static Set<SlimefunItemId> verified(SlimefunApi api) {
        Set<SlimefunItemId> hit = cached;
        if (hit != null) {
            return hit;
        }
        synchronized (WorldTalismanEffectProof.class) {
            if (cached != null) {
                return cached;
            }
            Set<SlimefunItemId> ids = new HashSet<>();
            for (var entry : TalismanSpec.all().entrySet()) {
                if (prove(entry.getKey(), entry.getValue())) {
                    ids.add(entry.getKey());
                }
            }
            cached = Set.copyOf(ids);
            return cached;
        }
    }

    private static boolean prove(SlimefunItemId id, TalismanSpec spec) {
        List<SlimefunItemId> carried = List.of(id);
        IntUnaryOperator alwaysProc = ignored -> 0;
        for (TalismanSpec.Trigger trigger : spec.triggers()) {
            switch (trigger) {
                case INCOMING_DAMAGE, PROJECTILE_INCOMING, FIRE_INCOMING, FALL_INCOMING, OUTGOING_MELEE -> {
                    DamageContext context = damageContextFor(trigger);
                    boolean targetPlayer = trigger != TalismanSpec.Trigger.OUTGOING_MELEE;
                    boolean attackerPlayer = trigger == TalismanSpec.Trigger.OUTGOING_MELEE;
                    if (TalismanCombat.tryActivate(
                                    context, carried, targetPlayer, attackerPlayer, alwaysProc)
                            .isPresent()) {
                        return true;
                    }
                }
                case BLOCK_BREAK, CROP_HARVEST, ENTITY_KILL, ENCHANT, SPRINT, EXP_GAIN -> {
                    if (TalismanProc.tryActivate(trigger, carried, alwaysProc).isPresent()) {
                        return true;
                    }
                }
                default -> {}
            }
        }
        return false;
    }

    private static DamageContext damageContextFor(TalismanSpec.Trigger trigger) {
        return switch (trigger) {
            case FIRE_INCOMING ->
                    new DamageContext(null, PROOF_TARGET, null, null, DamageType.FIRE, 5f);
            case PROJECTILE_INCOMING ->
                    new DamageContext(
                            PROOF_ATTACKER,
                            PROOF_TARGET,
                            null,
                            SlimefunItemId.parse("slimefun:explosive_bow"),
                            DamageType.PROJECTILE,
                            5f);
            case OUTGOING_MELEE ->
                    new DamageContext(
                            PROOF_ATTACKER,
                            UUID.fromString("00000000-0000-0000-0000-000000000090"),
                            SlimefunItemId.parse("slimefun:blade_of_vampires"),
                            null,
                            DamageType.MELEE,
                            5f);
            case FALL_INCOMING ->
                    new DamageContext(null, PROOF_TARGET, null, null, DamageType.OTHER, 5f);
            default ->
                    new DamageContext(
                            PROOF_ATTACKER, PROOF_TARGET, null, null, DamageType.MELEE, 5f);
        };
    }

    static void clearCacheForTests() {
        cached = null;
    }
}