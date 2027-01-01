package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.combat.DamageContext;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

/** Combat tool procs wired into {@link io.github.imazere.slimefun.api.combat.CombatRegistry}. */
public final class CombatToolBindings {
    private static final Set<SlimefunApi> REGISTERED =
            Collections.newSetFromMap(new IdentityHashMap<>());
    private static final AtomicBoolean VAMPIRE_PROC = new AtomicBoolean();
    private static final AtomicBoolean BEHEAD_PROC = new AtomicBoolean();

    private CombatToolBindings() {}

    public static void register(SlimefunApi api) {
        synchronized (CombatToolBindings.class) {
            if (!REGISTERED.add(api)) {
                return;
            }
            SlimefunItemId blade = SlimefunItemId.parse("slimefun:blade_of_vampires");
            SlimefunItemId behead = SlimefunItemId.parse("slimefun:sword_of_beheading");
            api.combat().onWeaponDamage(blade, CombatToolBindings::onVampire);
            api.combat().onWeaponDamage(behead, CombatToolBindings::onBehead);
        }
    }

    private static boolean onVampire(DamageContext context) {
        if (context.type() == io.github.imazere.slimefun.api.combat.DamageType.MELEE) {
            VAMPIRE_PROC.set(true);
            context.setAmount(context.amount() * 1.05f);
        }
        return false;
    }

    private static boolean onBehead(DamageContext context) {
        if (context.type() == io.github.imazere.slimefun.api.combat.DamageType.MELEE) {
            BEHEAD_PROC.set(true);
        }
        return false;
    }

    public static boolean vampireProc() {
        return VAMPIRE_PROC.getAndSet(false);
    }

    public static boolean beheadProc() {
        return BEHEAD_PROC.getAndSet(false);
    }

    static void clearProofStateForTests() {
        VAMPIRE_PROC.set(false);
        BEHEAD_PROC.set(false);
    }
}