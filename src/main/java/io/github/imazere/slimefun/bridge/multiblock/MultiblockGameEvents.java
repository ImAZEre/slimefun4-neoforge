package io.github.imazere.slimefun.bridge.multiblock;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Prediction;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.catalog.gameplay.MultiblockCraftLogic;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.multiblock.MatchedMultiblock;
import io.github.imazere.slimefun.api.multiblock.MultiblockInteraction;
import io.github.imazere.slimefun.bridge.inventory.LogicalItemStackBridge;
import io.github.imazere.slimefun.registry.ModDataComponents;

/**
 * Right-click → multiblock structure detection, craft dispatch, and inventory apply.
 *
 * <p>Supports held-item crafts and dispenser-inventory multi-ingredient crafts (support block under
 * the pedestal is typically a dispenser / chest {@link Container}).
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
        LogicalItemStack heldLogical = held == null || held.isEmpty()
                ? LogicalItemStack.EMPTY
                : LogicalItemStackBridge.fromItemStack(held);
        MultiblockInteraction interaction = new MultiblockInteraction(
                matched.get(),
                player.getUUID(),
                player.getScoreboardName(),
                true,
                heldLogical);
        Optional<BlockPos> containerPos = matched.get().containerBlockPos();
        BlockPos support = containerPos.orElse(BlockPos.ZERO);
        if (containerPos.isPresent()) {
            interaction.setInventoryOffer(readContainerOffer(level, support));
        }
        boolean handled = matched.get().definition().handler().onInteract(interaction);
        if (!handled) {
            return;
        }
        interaction
                .craftOutcome()
                .ifPresent(outcome -> applyCraft(player, held, level, containerPos, matched.get(), outcome));
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS_SERVER);
    }

    private static void applyCraft(
            Player player,
            ItemStack held,
            Level level,
            Optional<BlockPos> support,
            MatchedMultiblock matched,
            MultiblockInteraction.CraftOutcome outcome) {
        BlockPos origin = new BlockPos(
                matched.originX(), matched.originY(), matched.originZ());
        String brokenSpawnerMob = null;
        if ("reinforced_spawner".equals(outcome.result().path())) {
            brokenSpawnerMob = readBrokenSpawnerMob(level, support.orElse(BlockPos.ZERO), held, outcome);
        }
        ItemStack result = outcome.productOverride()
                .map(stack -> LogicalItemStackBridge.toItemStack(
                        stack.count() > 0 ? stack : stack.withCount(outcome.resultCount())))
                .orElseGet(() -> LogicalItemStackBridge.toItemStack(
                        LogicalItemStack.ofSlimefun(outcome.result(), outcome.resultCount())));
        if (result.isEmpty()) {
            return;
        }
        if (brokenSpawnerMob != null) {
            result.set(ModDataComponents.BROKEN_SPAWNER_ENTITY.get(), brokenSpawnerMob);
        }
        applyWalkingStickEnchant(player, result, outcome.result().path());
        ItemStack bonus = ItemStack.EMPTY;
        if ("ore_washer".equals(matched.definition().id().path())) {
            bonus = MultiblockCraftLogic.oreWasherBonus(outcome)
                    .map(b -> LogicalItemStackBridge.toItemStack(LogicalItemStack.ofSlimefun(b.item(), b.count())))
                    .orElse(ItemStack.EMPTY);
        }
        if (outcome.fromInventory() && support.isEmpty()) {
            return;
        }
        if (support.isPresent()) {
            BlockPos deliverySupport = support.get();
            if (!MultiblockOutputDelivery.canDeliver(level, origin, deliverySupport, result, bonus)) {
                return;
            }
            if (outcome.fromInventory()) {
                consumeFromContainer(level, deliverySupport, outcome.inventoryConsumptions());
            } else if (held == null || held.isEmpty() || held.getCount() < outcome.consumeHeld()) {
                return;
            } else {
                held.shrink(outcome.consumeHeld());
            }
            MultiblockOutputDelivery.deliver(level, origin, deliverySupport, result, bonus);
            return;
        }
        if (held == null || held.isEmpty() || held.getCount() < outcome.consumeHeld()) {
            return;
        }
        held.shrink(outcome.consumeHeld());
        giveOrDrop(player, result);
        if (!bonus.isEmpty()) {
            giveOrDrop(player, bonus);
        }
    }

    private static void giveOrDrop(Player player, ItemStack stack) {
        ItemStack copy = stack.copy();
        if (!player.getInventory().add(copy)) {
            player.drop(copy, false, Prediction.PREDICTED);
        }
    }

    private static String readBrokenSpawnerMob(
            Level level, BlockPos support, ItemStack held, MultiblockInteraction.CraftOutcome outcome) {
        if (held != null && !held.isEmpty()) {
            Optional<SlimefunItemId> heldId = LogicalItemStackBridge.fromItemStack(held).slimefunId();
            if (heldId.filter(id -> "broken_spawner".equals(id.path())).isPresent()) {
                String mob = held.get(ModDataComponents.BROKEN_SPAWNER_ENTITY.get());
                if (mob != null && !mob.isBlank()) {
                    return mob;
                }
            }
        }
        BlockEntity be = level.getBlockEntity(support);
        if (!(be instanceof Container container)) {
            return "minecraft:zombie";
        }
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack stack = container.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            Optional<SlimefunItemId> id = LogicalItemStackBridge.fromItemStack(stack).slimefunId();
            if (id.filter(sf -> "broken_spawner".equals(sf.path())).isEmpty()) {
                continue;
            }
            String mob = stack.get(ModDataComponents.BROKEN_SPAWNER_ENTITY.get());
            return mob != null && !mob.isBlank() ? mob : "minecraft:zombie";
        }
        return "minecraft:zombie";
    }

    private static List<LogicalItemStack> readContainerOffer(Level level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof Container container)) {
            return List.of();
        }
        int slots = Math.min(9, container.getContainerSize());
        List<LogicalItemStack> offered = new ArrayList<>(9);
        for (int i = 0; i < 9; i++) {
            if (i < slots) {
                ItemStack stack = container.getItem(i);
                if (stack == null || stack.isEmpty()) {
                    offered.add(LogicalItemStack.EMPTY);
                } else {
                    offered.add(LogicalItemStackBridge.fromItemStack(stack));
                }
            } else {
                offered.add(LogicalItemStack.EMPTY);
            }
        }
        return offered;
    }

    private static void consumeFromContainer(
            Level level, BlockPos pos, List<LogicalItemStack> consumptions) {
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof Container container)) {
            return;
        }
        for (LogicalItemStack need : consumptions) {
            int remaining = need.count();
            for (int i = 0; i < container.getContainerSize() && remaining > 0; i++) {
                ItemStack stack = container.getItem(i);
                if (stack == null || stack.isEmpty()) {
                    continue;
                }
                LogicalItemStack logical = LogicalItemStackBridge.fromItemStack(stack);
                if (!logical.sameItem(need)) {
                    continue;
                }
                int take = Math.min(remaining, stack.getCount());
                stack.shrink(take);
                remaining -= take;
            }
        }
        if (be instanceof net.minecraft.world.level.block.entity.BaseContainerBlockEntity base) {
            base.setChanged();
        }
    }

    private static Optional<SlimefunItemId> slimefunIdFromStack(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return Optional.empty();
        }
        return LogicalItemStackBridge.fromItemStack(stack).slimefunId();
    }

    private static void applyWalkingStickEnchant(Player player, ItemStack stack, String path) {
        int level = switch (path) {
            case "grandmas_walking_stick" -> 2;
            case "grandpas_walking_stick" -> 5;
            default -> 0;
        };
        if (level <= 0 || stack.isEmpty() || !(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        var lookup = serverLevel.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT);
        var key = net.minecraft.resources.ResourceKey.create(
                net.minecraft.core.registries.Registries.ENCHANTMENT, Identifier.parse("minecraft:knockback"));
        lookup.get(key).ifPresent(holder -> {
            ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
            mutable.set(holder, level);
            EnchantmentHelper.setEnchantments(stack, mutable.toImmutable());
        });
    }
}
