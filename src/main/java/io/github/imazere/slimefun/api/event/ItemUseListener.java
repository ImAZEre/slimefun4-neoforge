package io.github.imazere.slimefun.api.event;

/**
 * Called when a player uses a registered Slimefun item.
 *
 * @return {@code true} if handled (cancel vanilla interaction)
 */
@FunctionalInterface
public interface ItemUseListener {
    boolean onItemUse(ItemUseContext context);
}
