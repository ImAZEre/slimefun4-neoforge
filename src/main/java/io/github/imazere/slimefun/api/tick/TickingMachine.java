package io.github.imazere.slimefun.api.tick;

/**
 * A machine (or block) that wants work each server tick, subject to the global tick budget.
 */
@FunctionalInterface
public interface TickingMachine {
    /**
     * Performs one unit of machine work.
     *
     * @return approximate cost units consumed (minimum 1 if work was done; 0 if idle/skip)
     */
    int tick();
}
