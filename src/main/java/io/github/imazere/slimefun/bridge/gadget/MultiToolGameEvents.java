package io.github.imazere.slimefun.bridge.gadget;

import java.util.Optional;

import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.catalog.gameplay.MultiToolSpec;
import io.github.imazere.slimefun.api.item.ItemCharge;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.bridge.inventory.LogicalItemStackBridge;
import io.github.imazere.slimefun.registry.ModDataComponents;

/**
 * Multi-tool mode cycling (shift-use) and charged dig for matching block tags.
 */
@EventBusSubscriber(modid = Slimefun.MOD_ID)
public final class MultiToolGameEvents {
    private MultiToolGameEvents() {}

    @SubscribeEvent
    public static void onRightClick(PlayerInteractEvent.RightClickItem event) {
        Player player = event.getEntity();
        if (player.level().isClientSide() || !player.isShiftKeyDown()) {
            return;
        }
        ItemStack stack = event.getItemStack();
        Optional<MultiToolSpec> spec = resolve(stack);
        if (spec.isEmpty()) {
            return;
        }
        MultiToolSpec.Mode current = readMode(stack);
        MultiToolSpec.Mode next = current.next();
        stack.set(ModDataComponents.MULTI_TOOL_MODE.get(), next.name());
        player.sendSystemMessage(Component.literal("§aMulti-Tool mode: §e" + next.name()));
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onBreakBlock(BreakBlockEvent event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        Player player = event.getPlayer();
        ItemStack stack = player.getMainHandItem();
        Optional<MultiToolSpec> spec = resolve(stack);
        if (spec.isEmpty()) {
            return;
        }
        MultiToolSpec.Mode mode = readMode(stack);
        BlockState state = event.getState();
        if (!matchesMode(mode, state)) {
            return;
        }
        if (!drain(player, stack, spec.get())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        Player player = event.getEntity();
        if (player.isShiftKeyDown()) {
            return;
        }
        ItemStack stack = event.getItemStack();
        Optional<MultiToolSpec> spec = resolve(stack);
        if (spec.isEmpty()) {
            return;
        }
        MultiToolSpec.Mode mode = readMode(stack);
        BlockState state = event.getLevel().getBlockState(event.getPos());
        boolean acted = false;
        if (mode == MultiToolSpec.Mode.HOE) {
            // Till dirt / grass / dirt path into farmland (upstream multi-tool hoe mode).
            if (state.is(net.minecraft.world.level.block.Blocks.DIRT)
                    || state.is(net.minecraft.world.level.block.Blocks.GRASS_BLOCK)
                    || state.is(net.minecraft.world.level.block.Blocks.DIRT_PATH)) {
                event.getLevel()
                        .setBlock(
                                event.getPos(),
                                net.minecraft.world.level.block.Blocks.FARMLAND.defaultBlockState(),
                                3);
                acted = true;
            }
        } else if (mode == MultiToolSpec.Mode.SHEARS) {
            if (state.is(BlockTags.LEAVES)
                    || state.is(BlockTags.WOOL)
                    || state.is(BlockTags.WOOL_CARPETS)) {
                acted = event.getLevel().destroyBlock(event.getPos(), true, player);
            }
        }
        if (!acted) {
            return;
        }
        if (!drain(player, stack, spec.get())) {
            event.setCanceled(true);
            return;
        }
        event.setCanceled(true);
    }

    private static boolean drain(Player player, ItemStack stack, MultiToolSpec spec) {
        ItemCharge charge = readCharge(stack, spec.capacity());
        if (!charge.remove(MultiToolSpec.USE_COST)) {
            player.sendSystemMessage(Component.literal("§cMulti-Tool out of charge."));
            return false;
        }
        writeCharge(stack, charge);
        return true;
    }

    private static Optional<MultiToolSpec> resolve(ItemStack stack) {
        Optional<SlimefunItemId> id = LogicalItemStackBridge.fromItemStack(stack).slimefunId();
        if (id.isEmpty()) {
            return Optional.empty();
        }
        return MultiToolSpec.get(id.get());
    }

    private static MultiToolSpec.Mode readMode(ItemStack stack) {
        return MultiToolSpec.Mode.fromToken(stack.get(ModDataComponents.MULTI_TOOL_MODE.get()));
    }

    private static boolean matchesMode(MultiToolSpec.Mode mode, BlockState state) {
        return switch (mode) {
            case PICKAXE -> state.is(BlockTags.MINEABLE_WITH_PICKAXE);
            case AXE -> state.is(BlockTags.MINEABLE_WITH_AXE);
            case SHOVEL -> state.is(BlockTags.MINEABLE_WITH_SHOVEL);
            case HOE -> state.is(BlockTags.MINEABLE_WITH_HOE);
            case SHEARS -> state.is(BlockTags.LEAVES)
                    || state.is(BlockTags.WOOL)
                    || state.is(BlockTags.WOOL_CARPETS);
        };
    }

    private static ItemCharge readCharge(ItemStack stack, float capacity) {
        Float stored = stack.get(ModDataComponents.ITEM_CHARGE.get());
        float value = stored == null ? 0f : Math.min(capacity, Math.max(0f, stored));
        return new ItemCharge(capacity, value);
    }

    private static void writeCharge(ItemStack stack, ItemCharge charge) {
        stack.set(ModDataComponents.ITEM_CHARGE.get(), charge.stored());
    }
}
