package io.github.imazere.slimefun.bridge.gadget;

import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.bridge.inventory.LogicalItemStackBridge;
import io.github.imazere.slimefun.bridge.world.SlimefunBreakPermission;

/**
 * Gold pan loot tables and explosive pick/shovel radii.
 */
@EventBusSubscriber(modid = Slimefun.MOD_ID)
public final class ToolFxGameEvents {
    private static final SlimefunItemId GOLD_PAN = SlimefunItemId.parse("slimefun:gold_pan");
    private static final SlimefunItemId NETHER_GOLD_PAN = SlimefunItemId.parse("slimefun:nether_gold_pan");
    private static final SlimefunItemId EXPLOSIVE_PICK = SlimefunItemId.parse("slimefun:explosive_pickaxe");
    private static final SlimefunItemId EXPLOSIVE_SHOVEL = SlimefunItemId.parse("slimefun:explosive_shovel");

    private ToolFxGameEvents() {}

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        ItemStack stack = event.getItemStack();
        Optional<SlimefunItemId> id = LogicalItemStackBridge.fromItemStack(stack).slimefunId();
        if (id.isEmpty() || (!GOLD_PAN.equals(id.get()) && !NETHER_GOLD_PAN.equals(id.get()))) {
            return;
        }
        if (!(event.getTarget() instanceof net.minecraft.world.entity.decoration.ItemFrame)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Level level = event.getLevel();
        if (level.isClientSide()) {
            return;
        }
        ItemStack stack = event.getItemStack();
        Optional<SlimefunItemId> id = LogicalItemStackBridge.fromItemStack(stack).slimefunId();
        if (id.isEmpty()) {
            return;
        }
        boolean nether = NETHER_GOLD_PAN.equals(id.get());
        if (!GOLD_PAN.equals(id.get()) && !nether) {
            return;
        }
        if (tryPanAtBlock(event, nether)) {
            event.setCanceled(true);
        }
    }

    /** Used by {@link MultiToolGameEvents} when mimicking gold / nether gold pan. */
    public static boolean tryPanAtBlock(PlayerInteractEvent.RightClickBlock event, boolean nether) {
        Level level = event.getLevel();
        BlockState state = level.getBlockState(event.getPos());
        boolean gravel = state.is(Blocks.GRAVEL);
        boolean soul = state.is(Blocks.SOUL_SAND) || state.is(Blocks.SOUL_SOIL);
        if (nether ? !soul : !gravel) {
            return false;
        }
        Player player = event.getEntity();
        BlockPos panned = event.getPos().immutable();
        if (!SlimefunBreakPermission.mayBreakBlockForToolUse(player, level, panned)) {
            return false;
        }
        if (!(level instanceof ServerLevel serverLevel)) {
            return false;
        }
        serverLevel.playSound(
                null,
                panned,
                state.getSoundType().getStepSound(),
                net.minecraft.sounds.SoundSource.BLOCKS,
                1f,
                1f);
        serverLevel.destroyBlock(panned, false);
        ItemStack loot = panLoot(nether);
        net.minecraft.world.entity.item.ItemEntity dropped = new net.minecraft.world.entity.item.ItemEntity(
                serverLevel,
                panned.getX() + 0.5,
                panned.getY() + 0.5,
                panned.getZ() + 0.5,
                loot);
        serverLevel.addFreshEntity(dropped);
        return true;
    }

    @SubscribeEvent
    public static void onBreak(BreakBlockEvent event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        Player player = event.getPlayer();
        ItemStack stack = player.getMainHandItem();
        Optional<SlimefunItemId> id = LogicalItemStackBridge.fromItemStack(stack).slimefunId();
        if (id.isEmpty()) {
            return;
        }
        boolean pick = EXPLOSIVE_PICK.equals(id.get());
        boolean shovel = EXPLOSIVE_SHOVEL.equals(id.get());
        if (!pick && !shovel) {
            return;
        }
        if (!(event.getLevel() instanceof ServerLevel serverLevel)) {
            return;
        }
        BlockPos origin = event.getPos();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = shovel ? 0 : -1; dy <= (shovel ? 0 : 1); dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) {
                        continue;
                    }
                    BlockPos at = origin.offset(dx, dy, dz);
                    BlockState state = serverLevel.getBlockState(at);
                    if (state.isAir() || state.getDestroySpeed(serverLevel, at) < 0) {
                        continue;
                    }
                    if (shovel && state.getDestroySpeed(serverLevel, at) > 2.0F) {
                        continue;
                    }
                    serverLevel.destroyBlock(at, true, player);
                }
            }
        }
    }

    private static ItemStack panLoot(boolean nether) {
        double roll = ThreadLocalRandom.current().nextDouble() * 100.0;
        if (nether) {
            if (roll < 50) {
                return new ItemStack(Items.QUARTZ);
            }
            if (roll < 75) {
                return new ItemStack(Items.GOLD_NUGGET);
            }
            if (roll < 85) {
                return new ItemStack(Items.NETHER_WART);
            }
            if (roll < 93) {
                return new ItemStack(Items.BLAZE_POWDER);
            }
            if (roll < 98) {
                return new ItemStack(Items.GLOWSTONE_DUST);
            }
            return new ItemStack(Items.GHAST_TEAR);
        }
        if (roll < 40) {
            return new ItemStack(Items.FLINT);
        }
        if (roll < 60) {
            return new ItemStack(Items.CLAY_BALL);
        }
        if (roll < 95) {
            return LogicalItemStackBridge.toItemStack(
                    LogicalItemStack.ofSlimefun(SlimefunItemId.parse("slimefun:sifted_ore"), 1));
        }
        return new ItemStack(Items.IRON_NUGGET);
    }
}
