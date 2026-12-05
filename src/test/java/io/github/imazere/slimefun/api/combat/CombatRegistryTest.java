package io.github.imazere.slimefun.api.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.item.SlimefunItemId;

class CombatRegistryTest {
    @Test
    void toolModifierAndCancel() {
        CombatRegistry combat = new CombatRegistry();
        SlimefunItemId sword = SlimefunItemId.parse("slimefun:laser_sword");
        combat.onToolDamage(sword, (ctx, amount) -> amount * 2.0f);
        combat.onWeaponDamage(sword, ctx -> {
            if (ctx.amount() > 10) {
                ctx.cancel();
                return true;
            }
            return false;
        });

        DamageContext ctx = new DamageContext(
                UUID.randomUUID(), UUID.randomUUID(), sword, null, DamageType.MELEE, 6.0f);
        assertFalse(combat.dispatchDamage(ctx));
        assertTrue(ctx.isCanceled());
        assertEquals(12.0f, ctx.amount());
    }

    @Test
    void registersProjectile() {
        CombatRegistry combat = new CombatRegistry();
        SlimefunItemId id = SlimefunItemId.parse("slimefun:bolt");
        combat.registerProjectile(ProjectileDefinition.builder(id).baseDamage(3).build());
        assertEquals(1, combat.projectileCount());
        assertEquals(3.0f, combat.getProjectile(id).orElseThrow().baseDamage());
    }
}
