package io.github.imazere.slimefun.api.combat;

/**
 * Addon hook for entity damage involving Slimefun weapons / projectiles / gear.
 *
 * @return {@code true} if the event was handled (stop further listeners)
 */
@FunctionalInterface
public interface DamageListener {
    boolean onDamage(DamageContext context);
}
