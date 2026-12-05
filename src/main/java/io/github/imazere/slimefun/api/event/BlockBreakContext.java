package io.github.imazere.slimefun.api.event;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Player is breaking a block, optionally with a Slimefun tool / against a Slimefun block.
 */
public final class BlockBreakContext {
    private final UUID playerId;
    private final String playerName;
    private final int x;
    private final int y;
    private final int z;
    private final String brokenBlockId;
    private final SlimefunItemId brokenSlimefunId;
    private final SlimefunItemId toolSlimefunId;

    public BlockBreakContext(
            UUID playerId,
            String playerName,
            int x,
            int y,
            int z,
            String brokenBlockId,
            SlimefunItemId brokenSlimefunId,
            SlimefunItemId toolSlimefunId) {
        this.playerId = Objects.requireNonNull(playerId, "playerId");
        this.playerName = Objects.requireNonNull(playerName, "playerName");
        this.x = x;
        this.y = y;
        this.z = z;
        this.brokenBlockId = Objects.requireNonNull(brokenBlockId, "brokenBlockId");
        this.brokenSlimefunId = brokenSlimefunId;
        this.toolSlimefunId = toolSlimefunId;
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

    public String brokenBlockId() {
        return brokenBlockId;
    }

    public Optional<SlimefunItemId> brokenSlimefunId() {
        return Optional.ofNullable(brokenSlimefunId);
    }

    public Optional<SlimefunItemId> toolSlimefunId() {
        return Optional.ofNullable(toolSlimefunId);
    }
}
