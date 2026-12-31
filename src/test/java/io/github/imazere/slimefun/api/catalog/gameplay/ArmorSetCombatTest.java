package io.github.imazere.slimefun.api.catalog.gameplay;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.combat.DamageContext;
import io.github.imazere.slimefun.api.combat.DamageType;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

class ArmorSetCombatTest {
    @Test
    void mitigatesWhenWornArmorRegistered() {
        SlimefunApi api = SlimefunApi.createDefault();
        ArmorSetBindings.register(api);
        SlimefunItemId helmet = SlimefunItemId.parse("slimefun:damascus_steel_helmet");
        assertTrue(ArmorSetSpec.get(helmet).isPresent());

        DamageContext ctx = new DamageContext(
                null, UUID.randomUUID(), null, null, DamageType.MELEE, 20f);
        ctx.addWornArmor(helmet);
        assertTrue(ArmorSetCombat.mitigate(ctx));
        assertTrue(ctx.amount() < 20f);
    }
}