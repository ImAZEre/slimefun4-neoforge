package io.github.imazere.slimefun.bridge.combat;

import java.lang.reflect.Method;

import net.minecraft.world.entity.projectile.arrow.AbstractArrow;

/** Copies upstream whirlwind arrow fields when accessors are not public. */
final class WhirlwindArrowCopy {
    private static final Method SET_PIERCE;

    static {
        Method pierce = null;
        try {
            pierce = AbstractArrow.class.getDeclaredMethod("setPierceLevel", byte.class);
            pierce.setAccessible(true);
        } catch (ReflectiveOperationException ignored) {
            // pierce copy optional
        }
        SET_PIERCE = pierce;
    }

    private WhirlwindArrowCopy() {}

    static void copyFrom(AbstractArrow from, AbstractArrow to) {
        to.pickup = from.pickup;
        to.setCritArrow(from.isCritArrow());
        copyBaseDamage(from, to);
        copyPierce(from, to);
    }

    private static void copyBaseDamage(AbstractArrow from, AbstractArrow to) {
        try {
            var field = AbstractArrow.class.getDeclaredField("baseDamage");
            field.setAccessible(true);
            to.setBaseDamage(field.getDouble(from));
        } catch (ReflectiveOperationException ignored) {
            // leave default damage
        }
    }

    private static void copyPierce(AbstractArrow from, AbstractArrow to) {
        if (SET_PIERCE == null) {
            return;
        }
        try {
            SET_PIERCE.invoke(to, from.getPierceLevel());
        } catch (ReflectiveOperationException ignored) {
            // ignore
        }
    }
}