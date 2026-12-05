package io.github.imazere.slimefun.api.event;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Player right-clicked a Slimefun-bound block.
 */
public final class BlockInteractContext {
    private final SlimefunItemId blockId;
    private final UUID playerId;
    private final String playerName;
    private final int x;
    private final int y;
    private final int z;
    private final boolean mainHand;
    private final SlimefunItemId heldItemId;

    public BlockInteractContext(
            SlimefunItemId blockId,
            UUID playerId,
            String playerName,
            int x,
            int y,
            int z,
            boolean mainHand,
            SlimefunItemId heldItemId) {
        this.blockId = Objects.requireNonNull(blockId, "blockId");
        this.playerId = Objects.requireNonNull(playerId, "playerId");
        this.playerName = Objects.requireNonNull(playerName, "playerName");
        this.x = x;
        this.y = y;
        this.z = z;
        this.mainHand = mainHand;
        this.heldItemId = heldItemId;
    }

    public SlimefunItemId blockId() {
        return blockId;
    }

    public UUID playerId() {
        return playerId;
    }

    public String playerName() {
        return playerName;
    }

    public int x() {
        return x;
    }

    public int y() {
        return y;
    }

    public int z() {
        return z;
    }

    public boolean mainHand() {
        return mainHand;
    }

    public Optional<SlimefunItemId> heldItemId() {
        return Optional.ofNullable(heldItemId);
    }
}
