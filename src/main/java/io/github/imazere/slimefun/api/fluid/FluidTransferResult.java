package io.github.imazere.slimefun.api.fluid;

/**
 * Outcome of a (possibly multi-hop) fluid transfer with loss accounting.
 *
 * @param requestedMb caller-requested amount
 * @param extractedMb milli-buckets removed from the source
 * @param deliveredMb milli-buckets inserted into the sink
 * @param lostMb milli-buckets destroyed by pipe resistance along the path
 * @param hops number of edges traversed (0 when from == to)
 */
public record FluidTransferResult(
        long requestedMb, long extractedMb, long deliveredMb, long lostMb, int hops) {
    public static final FluidTransferResult NONE = new FluidTransferResult(0, 0, 0, 0, 0);

    public FluidTransferResult {
        if (requestedMb < 0 || extractedMb < 0 || deliveredMb < 0 || lostMb < 0 || hops < 0) {
            throw new IllegalArgumentException("amounts and hops must be >= 0");
        }
    }

    public boolean moved() {
        return extractedMb > 0;
    }
}
