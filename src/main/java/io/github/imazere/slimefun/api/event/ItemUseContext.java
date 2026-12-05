package io.github.imazere.slimefun.api.event;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Player used (right-clicked with) a Slimefun item in air or on a block.
 */
public final class ItemUseContext {
    private final SlimefunItemId itemId;
    private final UUID playerId;
    private final String playerName;
    private final boolean mainHand;
    private final Integer targetX;
    private final Integer targetY;
    private final Integer targetZ;
    private final String targetBlockId;

    public ItemUseContext(
            SlimefunItemId itemId,
            UUID playerId,
            String playerName,
            boolean mainHand,
            Integer targetX,
            Integer targetY,
            Integer targetZ,
            String targetBlockId) {
        this.itemId = Objects.requireNonNull(itemId, "itemId");
        this.playerId = Objects.requireNonNull(playerId, "playerId");
        this.playerName = Objects.requireNonNull(playerName, "playerName");
        this.mainHand = mainHand;
        this.targetX = targetX;
        this.targetY = targetY;
        this.targetZ = targetZ;
        this.targetBlockId = targetBlockId;
    }

    public static ItemUseContext inAir(
            SlimefunItemId itemId, UUID playerId, String playerName, boolean mainHand) {
        return new ItemUseContext(itemId, playerId, playerName, mainHand, null, null, null, null);
    }

    public SlimefunItemId itemId() {
        return itemId;
    }

    public UUID playerId() {
        return playerId;
    }

    public String playerName() {
        return playerName;
    }

    public boolean mainHand() {
        return mainHand;
    }

    public Optional<String> targetBlockId() {
        return Optional.ofNullable(targetBlockId);
    }

    public boolean hasTargetBlock() {
        return targetX != null;
    }

    public Optional<Integer> targetX() {
        return Optional.ofNullable(targetX);
    }

    public Optional<Integer> targetY() {
        return Optional.ofNullable(targetY);
    }

    public Optional<Integer> targetZ() {
        return Optional.ofNullable(targetZ);
    }
}
