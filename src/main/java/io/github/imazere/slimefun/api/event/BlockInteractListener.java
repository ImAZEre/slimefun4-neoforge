package io.github.imazere.slimefun.api.event;

/**
 * Called when a player right-clicks a Slimefun block.
 *
 * @return {@code true} if handled (cancel vanilla)
 */
@FunctionalInterface
public interface BlockInteractListener {
    boolean onBlockInteract(BlockInteractContext context);
}
