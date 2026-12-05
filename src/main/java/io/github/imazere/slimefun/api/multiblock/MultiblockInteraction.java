package io.github.imazere.slimefun.api.multiblock;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Context for a player interacting with a matched multiblock.
 */
public final class MultiblockInteraction {
    private final MatchedMultiblock matched;
    private final UUID playerId;
    private final String playerName;
    private final boolean mainHand;

    public MultiblockInteraction(
            MatchedMultiblock matched, UUID playerId, String playerName, boolean mainHand) {
        this.matched = Objects.requireNonNull(matched, "matched");
        this.playerId = Objects.requireNonNull(playerId, "playerId");
        this.playerName = Objects.requireNonNull(playerName, "playerName");
        this.mainHand = mainHand;
    }

    public MatchedMultiblock matched() {
        return matched;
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

    public MultiblockDefinition definition() {
        return matched.definition();
    }
}
