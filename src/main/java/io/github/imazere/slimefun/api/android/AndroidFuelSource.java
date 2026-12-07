package io.github.imazere.slimefun.api.android;

/**
 * Upstream {@code AndroidFuelSource}: solid (T1), liquid (T2), nuclear (T3).
 */
public enum AndroidFuelSource {
    SOLID,
    LIQUID,
    NUCLEAR;

    public static AndroidFuelSource forTier(int tier) {
        return switch (tier) {
            case 1 -> SOLID;
            case 2 -> LIQUID;
            case 3 -> NUCLEAR;
            default -> throw new IllegalArgumentException("Unsupported android tier: " + tier);
        };
    }
}
