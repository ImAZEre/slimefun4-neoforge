package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.Objects;

import io.github.imazere.slimefun.api.combat.DamageContext;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Aggregates worn {@link ArmorSetSpec} pieces and scales incoming damage (upstream armor tiers).
 */
public final class ArmorSetCombat {
    private ArmorSetCombat() {}

    /** {@link ArmorSetBindings} installs this as a global damage listener. */
    public static boolean mitigate(DamageContext context) {
        Objects.requireNonNull(context, "context");
        float factor = 1.0f;
        float total = 0f;
        for (SlimefunItemId worn : context.wornArmorIds()) {
            total += ArmorSetSpec.get(worn).map(ArmorSetSpec::damageReduction).orElse(0f);
        }
        if (total > 0f) {
            factor = Math.max(0.1f, 1.0f - Math.min(0.75f, total));
            context.setAmount(context.amount() * factor);
        }
        return true;
    }
}