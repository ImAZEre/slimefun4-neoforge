package io.github.imazere.slimefun.api.multiblock;

/**
 * Addon callback invoked when a matched multiblock is interacted with.
 *
 * @return {@code true} if the interaction was handled (cancel vanilla)
 */
@FunctionalInterface
public interface MultiblockHandler {
    boolean onInteract(MultiblockInteraction interaction);
}
