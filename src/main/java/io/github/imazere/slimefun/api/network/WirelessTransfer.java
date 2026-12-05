package io.github.imazere.slimefun.api.network;

import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.BiFunction;

/**
 * Caller-owned transfer helpers between wireless endpoints on a channel.
 *
 * <p>The network only tracks topology; this utility iterates input→output pairs and delegates the
 * actual move to the supplied function (energy / items / fluids).
 */
public final class WirelessTransfer {
    private WirelessTransfer() {}

    /**
     * Attempts transfers from each input endpoint to each output endpoint on {@code channelId}.
     *
     * @param mover receives (fromEndpointId, toEndpointId) and returns amount moved (&gt;= 0)
     * @return total amount reported moved by {@code mover}
     */
    public static long transferAll(
            WirelessNetwork network, UUID channelId, BiFunction<UUID, UUID, Long> mover) {
        Objects.requireNonNull(network, "network");
        Objects.requireNonNull(channelId, "channelId");
        Objects.requireNonNull(mover, "mover");
        List<WirelessEndpoint> inputs = network.inputsOn(channelId);
        List<WirelessEndpoint> outputs = network.outputsOn(channelId);
        long total = 0L;
        for (WirelessEndpoint input : inputs) {
            for (WirelessEndpoint output : outputs) {
                if (input.id().equals(output.id())) {
                    continue;
                }
                Long moved = mover.apply(input.id(), output.id());
                if (moved != null && moved > 0) {
                    total += moved;
                }
            }
        }
        return total;
    }
}
