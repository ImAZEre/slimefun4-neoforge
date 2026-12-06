package io.github.imazere.slimefun.api.android;

/**
 * Upstream android specialty gate for script instructions.
 */
public enum AndroidType {
    NONE,
    NON_FIGHTER,
    MINER,
    FIGHTER,
    WOODCUTTER,
    FISHERMAN,
    FARMER,
    ADVANCED_FARMER;

    public boolean allows(AndroidType required) {
        if (required == NONE) {
            return true;
        }
        if (required == NON_FIGHTER) {
            return this != FIGHTER;
        }
        if (this == ADVANCED_FARMER && required == FARMER) {
            return true;
        }
        return this == required;
    }
}
