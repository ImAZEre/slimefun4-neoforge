package io.github.imazere.slimefun.api.fluid;

/**
 * Per-edge pipe metadata used by multi-hop transfer and pressure-limited flow.
 *
 * @param throughputMb maximum milli-buckets that may cross this edge in one transfer
 * @param resistance loss factor in {@code [0, 1)}; delivered ≈ amount × ∏(1 − resistance)
 */
public record FluidPipeProperties(long throughputMb, double resistance) {
    /** Unlimited throughput, no loss (preserves legacy direct hops). */
    public static final FluidPipeProperties DEFAULT = new FluidPipeProperties(Long.MAX_VALUE, 0.0);

    /** Typical pipe: 1 bucket/tick class throughput with light per-hop loss. */
    public static final FluidPipeProperties PIPE = new FluidPipeProperties(1_000L, 0.02);

    /** Pressurized pipe: higher throughput, lower loss. */
    public static final FluidPipeProperties PRESSURIZED = new FluidPipeProperties(8_000L, 0.005);

    public FluidPipeProperties {
        if (throughputMb < 0) {
            throw new IllegalArgumentException("throughputMb must be >= 0");
        }
        if (resistance < 0.0 || resistance >= 1.0) {
            throw new IllegalArgumentException("resistance must be in [0, 1)");
        }
    }

    public static FluidPipeProperties of(long throughputMb, double resistance) {
        return new FluidPipeProperties(throughputMb, resistance);
    }
}
