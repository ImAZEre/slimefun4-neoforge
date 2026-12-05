package io.github.imazere.slimefun.api.event;

/**
 * Called when a player breaks a block with / as a Slimefun-related action.
 *
 * @return {@code true} if handled (cancel the break)
 */
@FunctionalInterface
public interface BlockBreakListener {
    boolean onBlockBreak(BlockBreakContext context);
}
