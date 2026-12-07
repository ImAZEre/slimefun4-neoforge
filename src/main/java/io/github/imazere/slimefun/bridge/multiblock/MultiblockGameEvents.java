package io.github.imazere.slimefun.bridge.multiblock;

import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.multiblock.MatchedMultiblock;
import io.github.imazere.slimefun.api.multiblock.MultiblockInteraction;
import io.github.imazere.slimefun.bridge.inventory.LogicalItemStackBridge;

/**
 * Right-click → multiblock structure detection, craft dispatch, and inventory apply.
 */
@EventBusSubscriber(modid = Slimefun.MOD_ID)
public final class MultiblockGameEvents {
    private MultiblockGameEvents() {}

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Level level = event.getLevel();
        if (level.isClientSide()) {
            return;
        }
        if (event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }

        BlockPos pos = event.getPos();
        LevelStructureWorldView view = new LevelStructureWorldView(level);
        Optional<String> triggerId = view.blockIdAt(pos.getX(), pos.getY(), pos.getZ());
        if (triggerId.isEmpty()) {
            return;
        }

        Optional<MatchedMultiblock> matched = Slimefun.api()
                .multiblocks()
                .matchAt(view, pos.getX(), pos.getY(), pos.getZ(), triggerId.get());
        if (matched.isEmpty()) {
            return;
        }

        Player player = event.getEntity();
        ItemStack held = event.getItemStack();
        SlimefunItemId heldItemId = slimefunIdFromStack(held).orElse(null);
        int heldCount = heldItemId == null || held == null || held.isEmpty() ? 0 : held.getCount();
        MultiblockInteraction interaction = new MultiblockInteraction(
                matched.get(),
                player.getUUID(),
                player.getScoreboardName(),
                true,
                heldItemId,
                heldCount);
        boolean handled = matched.get().definition().handler().onInteract(interaction);
        if (!handled) {
            return;
        }
        interaction.craftOutcome().ifPresent(outcome -> applyCraft(player, held, outcome));
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS_SERVER);
    }

    private static void applyCraft(
            Player player, ItemStack held, MultiblockInteraction.CraftOutcome outcome) {
        if (held == null || held.isEmpty() || held.getCount() < outcome.consumeHeld()) {
            return;
        }
        held.shrink(outcome.consumeHeld());
        ItemStack result = LogicalItemStackBridge.toItemStack(
                LogicalItemStack.ofSlimefun(outcome.result(), outcome.resultCount()));
        if (result.isEmpty()) {
            return;
        }
        if (!player.getInventory().add(result)) {
            player.drop(result, false, Prediction.PREDICTED);
        }
    }

    private static Optional<SlimefunItemId> slimefunIdFromStack(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return Optional.empty();
        }
        return LogicalItemStackBridge.fromItemStack(stack).slimefunId();
    }
}
