package io.github.imazere.slimefun.api.catalog.gameplay;

/**
 * AbstractFurnace-shaped cook / burn progress exposed by enhanced furnace logics for BE bridging.
 *
 * <p>Field semantics match vanilla furnace container data: lit time remaining, lit duration,
 * cooking progress, and cooking total.
 */
public interface FurnaceCookState {
    /** Remaining fuel burn ticks (vanilla {@code litTimeRemaining}). */
    int litTimeRemaining();

    /** Total burn duration for the current fuel item (vanilla {@code litTotalTime}). */
    int litTotalTime();

    /** Current cooking progress ticks (vanilla {@code cookingTimer}). */
    int cookingTimer();

    /** Ticks required to finish the current recipe (vanilla {@code cookingTotalTime}). */
    int cookingTotalTime();

    default boolean isLit() {
        return litTimeRemaining() > 0;
    }

    default float cookProgress() {
        int total = cookingTotalTime();
        if (total <= 0) {
            return 0f;
        }
        return Math.min(1f, (float) cookingTimer() / (float) total);
    }

    default float litProgress() {
        int total = litTotalTime();
        if (total <= 0) {
            return 0f;
        }
        return Math.min(1f, (float) litTimeRemaining() / (float) total);
    }
}
