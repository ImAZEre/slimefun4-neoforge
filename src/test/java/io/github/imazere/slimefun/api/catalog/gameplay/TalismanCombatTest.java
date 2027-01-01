package io.github.imazere.slimefun.api.catalog.gameplay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.combat.DamageContext;
import io.github.imazere.slimefun.api.combat.DamageType;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

class TalismanCombatTest {
    @Test
    void warriorCancelsIncomingDamageWhenChanceHits() {
        DamageContext context = new DamageContext(
                UUID.randomUUID(),
                UUID.randomUUID(),
                null,
                null,
                DamageType.ENTITY_ATTACK,
                8f);
        Optional<TalismanCombat.Activation> activation = TalismanCombat.tryActivate(
                context,
                List.of(SlimefunItemId.parse("slimefun:warrior_talisman")),
                true,
                false,
                bound -> 0);
        assertTrue(activation.isPresent());
        assertTrue(context.isCanceled());
        assertEquals(
                SlimefunItemId.parse("slimefun:warrior_talisman"), activation.get().talismanId());
    }

    @Test
    void knightAndWarriorBothAttemptOnEntityAttack() {
        DamageContext context = new DamageContext(
                UUID.randomUUID(),
                UUID.randomUUID(),
                null,
                null,
                DamageType.ENTITY_ATTACK,
                8f);
        var activations = TalismanCombat.tryActivateAll(
                context,
                List.of(
                        SlimefunItemId.parse("slimefun:knight_talisman"),
                        SlimefunItemId.parse("slimefun:warrior_talisman")),
                null,
                true,
                false,
                bound -> 0);
        assertEquals(2, activations.size());
    }

    @Test
    void angelIgnoresMelee() {
        DamageContext context = new DamageContext(
                UUID.randomUUID(),
                UUID.randomUUID(),
                null,
                null,
                DamageType.MELEE,
                4f);
        Optional<TalismanCombat.Activation> activation = TalismanCombat.tryActivate(
                context,
                List.of(SlimefunItemId.parse("slimefun:angel_talisman")),
                true,
                false,
                bound -> 0);
        assertTrue(activation.isEmpty());
    }
}
