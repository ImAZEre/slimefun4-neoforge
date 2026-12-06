package io.github.imazere.slimefun.bridge.multiblock;

import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.multiblock.MatchedMultiblock;
import io.github.imazere.slimefun.api.multiblock.MultiblockInteraction;
import io.github.imazere.slimefun.bridge.inventory.LogicalItemStackBridge;

/**
 * Right-click → multiblock structure detection and handler dispatch.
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
        SlimefunItemId heldItemId = slimefunIdFromStack(event.getItemStack()).orElse(null);
        MultiblockInteraction interaction = new MultiblockInteraction(
                matched.get(), player.getUUID(), player.getScoreboardName(), true, heldItemId);
        boolean handled = matched.get().definition().handler().onInteract(interaction);
        if (handled) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS_SERVER);
        }
    }

    private static Optional<SlimefunItemId> slimefunIdFromStack(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return Optional.empty();
        }
        return LogicalItemStackBridge.fromItemStack(stack).slimefunId();
    }
}
