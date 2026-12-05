package io.github.imazere.slimefun.api.persistence;

/**
 * Version tag for Slimefun world / chunk / block persistence payloads.
 *
 * <p>Bump {@link #CURRENT} when the on-disk schema changes. Full migration pipelines are not
 * implemented yet; loaders should reject unsupported versions via {@link #isCompatible(int)}.
 */
public final class PersistenceVersion {
    /** Current schema version written by this core build. */
    public static final int CURRENT = 1;

    /** Oldest schema version this build can still read (inclusive). */
    public static final int MIN_SUPPORTED = 1;

    private PersistenceVersion() {}

    public static boolean isCompatible(int version) {
        return version >= MIN_SUPPORTED && version <= CURRENT;
    }
}
