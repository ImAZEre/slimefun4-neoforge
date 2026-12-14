package io.github.imazere.slimefun.bridge.event;

import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.event.BlockBreakContext;
import io.github.imazere.slimefun.api.event.BlockInteractContext;
import io.github.imazere.slimefun.api.event.ItemUseContext;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.bridge.inventory.LogicalItemStackBridge;
import io.github.imazere.slimefun.bridge.machine.MachineBlock;
import io.github.imazere.slimefun.bridge.world.SlimefunBlockBreakHooks;

/**
 * NeoForge → addon listener bridge for item use, Slimefun block interact, and block break.
 */
@EventBusSubscriber(modid = Slimefun.MOD_ID)
public final class AddonListenerGameEvents {
    private AddonListenerGameEvents() {}

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Level level = event.getLevel();
        if (level.isClientSide()) {
            return;
        }

        Player player = event.getEntity();
        InteractionHand hand = event.getHand();
        boolean mainHand = hand == InteractionHand.MAIN_HAND;
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        ItemStack held = event.getItemStack();

        Optional<SlimefunItemId> heldId = slimefunIdFromStack(held);
        Optional<SlimefunItemId> blockId = slimefunIdFromBlock(state);

        if (blockId.isPresent()) {
            BlockInteractContext interact = new BlockInteractContext(
                    blockId.get(),
                    player.getUUID(),
                    player.getScoreboardName(),
                    pos.getX(),
                    pos.getY(),
                    pos.getZ(),
                    mainHand,
                    heldId.orElse(null));
            if (Slimefun.api().listeners().dispatchBlockInteract(interact)) {
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.SUCCESS_SERVER);
                return;
            }
        }

        if (heldId.isPresent()) {
            ItemUseContext use = new ItemUseContext(
                    heldId.get(),
                    player.getUUID(),
                    player.getScoreboardName(),
                    mainHand,
                    pos.getX(),
                    pos.getY(),
                    pos.getZ(),
                    blockRegistryId(state));
            if (Slimefun.api().listeners().dispatchItemUse(use)) {
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.SUCCESS_SERVER);
            }
        }
    }

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        Level level = event.getLevel();
        if (level.isClientSide()) {
            return;
        }

        ItemStack held = event.getItemStack();
        Optional<SlimefunItemId> heldId = slimefunIdFromStack(held);
        if (heldId.isEmpty()) {
            return;
        }

        Player player = event.getEntity();
        ItemUseContext use = ItemUseContext.inAir(
                heldId.get(),
                player.getUUID(),
                player.getScoreboardName(),
                event.getHand() == InteractionHand.MAIN_HAND);
        if (Slimefun.api().listeners().dispatchItemUse(use)) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS_SERVER);
        }
    }

    @SubscribeEvent
    public static void onBreakBlock(BreakBlockEvent event) {
        LevelAccessor level = event.getLevel();
        if (level.isClientSide()) {
            return;
        }

        Player player = event.getPlayer();
        BlockPos pos = event.getPos();
        BlockState state = event.getState();
        ItemStack tool = player.getMainHandItem();

        Optional<SlimefunItemId> toolId = slimefunIdFromStack(tool);
        Optional<SlimefunItemId> brokenSf = slimefunIdFromBlock(state);
        if (toolId.isEmpty() && brokenSf.isEmpty()) {
            return;
        }

        // Area extra-breaks skip tool listeners so onSlimefunBlockBreak still runs.
        SlimefunItemId dispatchTool = SlimefunBlockBreakHooks.isAreaBreak() ? null : toolId.orElse(null);
        if (dispatchTool == null && brokenSf.isEmpty()) {
            return;
        }

        BlockBreakContext context = new BlockBreakContext(
                player.getUUID(),
                player.getScoreboardName(),
                pos.getX(),
                pos.getY(),
                pos.getZ(),
                blockRegistryId(state),
                brokenSf.orElse(null),
                dispatchTool);
        if (Slimefun.api().listeners().dispatchBlockBreak(context)) {
            event.setCanceled(true);
            event.setNotifyClient(true);
        }
    }

    private static Optional<SlimefunItemId> slimefunIdFromStack(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return Optional.empty();
        }
        return LogicalItemStackBridge.fromItemStack(stack).slimefunId();
    }

    private static Optional<SlimefunItemId> slimefunIdFromBlock(BlockState state) {
        if (state == null || state.isAir()) {
            return Optional.empty();
        }
        if (state.getBlock() instanceof MachineBlock machineBlock) {
            return Optional.of(machineBlock.slimefunId());
        }
        Identifier key = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        SlimefunItemId candidate = new SlimefunItemId(key.getNamespace(), key.getPath());
        try {
            if (Slimefun.getInstance().itemBridge().isBound(candidate)) {
                return Optional.of(candidate);
            }
        } catch (IllegalStateException ignored) {
            // Mod not constructed (unit tests).
        }
        return Optional.empty();
    }

    private static String blockRegistryId(BlockState state) {
        Block block = state.getBlock();
        if (block instanceof MachineBlock machineBlock) {
            return machineBlock.slimefunId().toString();
        }
        return BuiltInRegistries.BLOCK.getKey(block).toString();
    }
}
