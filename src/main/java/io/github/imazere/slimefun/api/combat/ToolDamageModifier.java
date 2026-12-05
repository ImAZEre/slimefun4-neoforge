package io.github.imazere.slimefun.api.combat;

/**
 * Scales or replaces tool/weapon damage before it is applied.
 *
 * @return the modified damage amount (must be &gt;= 0)
 */
@FunctionalInterface
public interface ToolDamageModifier {
    float modify(DamageContext context, float currentAmount);
}
