package io.github.imazere.slimefun.bridge.energy;

/**
 * Converts between abstract Slimefun energy units and Forge Energy (FE) integers.
 *
 * <p>Default ratio is 1:1. FE transfer APIs use {@code int}; values are clamped to
 * {@link Integer#MAX_VALUE}.
 */
public final class EnergyConversion {
    public static final int DEFAULT_FE_PER_SF = 1;

    private final int fePerSf;

    public EnergyConversion(int fePerSf) {
        if (fePerSf <= 0) {
            throw new IllegalArgumentException("fePerSf must be > 0");
        }
        this.fePerSf = fePerSf;
    }

    public static EnergyConversion defaults() {
        return new EnergyConversion(DEFAULT_FE_PER_SF);
    }

    public int fePerSf() {
        return fePerSf;
    }

    /**
     * Converts SF energy to FE, clamping to {@link Integer#MAX_VALUE}.
     */
    public int toFe(long sfEnergy) {
        if (sfEnergy < 0) {
            throw new IllegalArgumentException("sfEnergy must be >= 0");
        }
        if (sfEnergy == 0) {
            return 0;
        }
        long product = sfEnergy * (long) fePerSf;
        if (product < 0 || product > Integer.MAX_VALUE) {
            return Integer.MAX_VALUE;
        }
        return (int) product;
    }

    /**
     * Converts FE energy to SF units (truncating incomplete ratios).
     */
    public long toSf(int feEnergy) {
        if (feEnergy < 0) {
            throw new IllegalArgumentException("feEnergy must be >= 0");
        }
        return feEnergy / (long) fePerSf;
    }

    /**
     * FE remainder that does not form a whole SF unit at the current ratio.
     */
    public int leftoverFe(int feEnergy) {
        if (feEnergy < 0) {
            throw new IllegalArgumentException("feEnergy must be >= 0");
        }
        return feEnergy % fePerSf;
    }
}
