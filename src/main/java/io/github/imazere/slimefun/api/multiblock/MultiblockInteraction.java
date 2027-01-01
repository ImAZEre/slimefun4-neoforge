package io.github.imazere.slimefun.api.multiblock;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Context for a player interacting with a matched multiblock.
 *
 * <p>Handlers may call {@link #acceptCraft} so the world bridge can shrink the held stack and give
 * the result without the API depending on Minecraft types.
 */
public final class MultiblockInteraction {
    private final MatchedMultiblock matched;
    private final UUID playerId;
    private final String playerName;
    private final boolean mainHand;
    private final LogicalItemStack heldStack;
    private final SlimefunItemId heldItemId;
    private final int heldCount;
    private List<LogicalItemStack> inventoryOffer = List.of();
    private CraftOutcome craftOutcome;

    public MultiblockInteraction(
            MatchedMultiblock matched, UUID playerId, String playerName, boolean mainHand) {
        this(matched, playerId, playerName, mainHand, null, 0);
    }

    public MultiblockInteraction(
            MatchedMultiblock matched,
            UUID playerId,
            String playerName,
            boolean mainHand,
            SlimefunItemId heldItemId) {
        this(matched, playerId, playerName, mainHand, heldItemId, heldItemId == null ? 0 : 1);
    }

    public MultiblockInteraction(
            MatchedMultiblock matched,
            UUID playerId,
            String playerName,
            boolean mainHand,
            SlimefunItemId heldItemId,
            int heldCount) {
        this(
                matched,
                playerId,
                playerName,
                mainHand,
                heldItemId == null || heldCount <= 0
                        ? LogicalItemStack.EMPTY
                        : LogicalItemStack.ofSlimefun(heldItemId, heldCount));
    }

    public MultiblockInteraction(
            MatchedMultiblock matched,
            UUID playerId,
            String playerName,
            boolean mainHand,
            LogicalItemStack heldStack) {
        this.matched = Objects.requireNonNull(matched, "matched");
        this.playerId = Objects.requireNonNull(playerId, "playerId");
        this.playerName = Objects.requireNonNull(playerName, "playerName");
        this.mainHand = mainHand;
        LogicalItemStack stack = heldStack == null ? LogicalItemStack.EMPTY : heldStack;
        this.heldStack = stack;
        if (stack.isEmpty()) {
            this.heldItemId = null;
            this.heldCount = 0;
        } else {
            this.heldItemId = stack.slimefunId().orElse(null);
            this.heldCount = stack.count();
        }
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

  /** Full logical stack in the interacting hand (vanilla or Slimefun). */
    public LogicalItemStack heldStack() {
        return heldStack;
    }

    /** Slimefun id of the item held in the interacting hand, when present. */
    public Optional<SlimefunItemId> heldItemId() {
        return Optional.ofNullable(heldItemId);
    }

    /** Count of the held stack (0 when empty). */
    public int heldCount() {
        return heldCount;
    }

    /** Optional dispenser / adjacent inventory stacks for multi-ingredient crafts. */
    public List<LogicalItemStack> inventoryOffer() {
        return inventoryOffer;
    }

    public void setInventoryOffer(List<LogicalItemStack> offer) {
        this.inventoryOffer = offer == null ? List.of() : List.copyOf(offer);
    }

    public MultiblockDefinition definition() {
        return matched.definition();
    }

    /** Records a successful craft for the bridge to apply to the player inventory. */
    public void acceptCraft(CraftOutcome outcome) {
        this.craftOutcome = Objects.requireNonNull(outcome, "outcome");
    }

    public Optional<CraftOutcome> craftOutcome() {
        return Optional.ofNullable(craftOutcome);
    }

    /**
     * @param result item id produced
     * @param consumeHeld how many items to remove from the interacting hand (0 for inventory crafts)
     * @param resultCount how many result items to give
     * @param inventoryConsumptions stacks to remove from a dispenser / adjacent inventory
     */
    public record CraftOutcome(
            SlimefunItemId result,
            int consumeHeld,
            int resultCount,
            List<LogicalItemStack> inventoryConsumptions,
            Optional<LogicalItemStack> productOverride) {
        public CraftOutcome(SlimefunItemId result, int consumeHeld, int resultCount) {
            this(result, consumeHeld, resultCount, List.of(), Optional.empty());
        }

        public CraftOutcome(
                SlimefunItemId result,
                int consumeHeld,
                int resultCount,
                List<LogicalItemStack> inventoryConsumptions) {
            this(result, consumeHeld, resultCount, inventoryConsumptions, Optional.empty());
        }

        public CraftOutcome {
            Objects.requireNonNull(result, "result");
            Objects.requireNonNull(inventoryConsumptions, "inventoryConsumptions");
            Objects.requireNonNull(productOverride, "productOverride");
            inventoryConsumptions = List.copyOf(inventoryConsumptions);
            if (consumeHeld < 0) {
                throw new IllegalArgumentException("consumeHeld must be >= 0");
            }
            if (consumeHeld == 0 && inventoryConsumptions.isEmpty()) {
                throw new IllegalArgumentException("craft must consume held or inventory items");
            }
            if (resultCount <= 0) {
                throw new IllegalArgumentException("resultCount must be > 0");
            }
        }

        public boolean fromInventory() {
            return !inventoryConsumptions.isEmpty();
        }
    }
}
