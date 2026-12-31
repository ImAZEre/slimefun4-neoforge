package io.github.imazere.slimefun.bridge.gadget;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.bridge.inventory.LogicalItemStackBridge;

/** Upstream climbing pick: tagged surfaces, dual wield, cooldown, efficiency boost. */
@EventBusSubscriber(modid = Slimefun.MOD_ID)
public final class ClimbingPickGameEvents {
    private static final Identifier STRONG_TAG =
            Identifier.fromNamespaceAndPath(Slimefun.MOD_ID, "climbing_pick_strong_surfaces");
    private static final Identifier WEAK_TAG =
            Identifier.fromNamespaceAndPath(Slimefun.MOD_ID, "climbing_pick_weak_surfaces");
    private static final TagKey<Block> STRONG_SURFACES = TagKey.create(Registries.BLOCK, STRONG_TAG);
    private static final TagKey<Block> WEAK_SURFACES = TagKey.create(Registries.BLOCK, WEAK_TAG);

    private static final long COOLDOWN_TICKS = 4L;
    private static final double MAX_DISTANCE_SQ = 4.4 * 4.4;
    private static final double STRONG_SURFACE_DEFAULT = 1.0;
    private static final double WEAK_SURFACE_DEFAULT = 0.6;
    private static final double EFFICIENCY_MODIFIER = 0.125;
    private static final Map<UUID, Long> COOLDOWN_UNTIL = new ConcurrentHashMap<>();

    private ClimbingPickGameEvents() {}

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        Player player = event.getEntity();
        ItemStack main = event.getItemStack();
        if (!"climbing_pick".equals(slimefunPath(main))) {
            return;
        }
        InteractionHand hand = event.getHand();
        ItemStack off = player.getOffhandItem();
        if (!pathEquals(off, "climbing_pick")) {
            return;
        }
        Direction face = event.getFace();
        if (face == Direction.UP || face == Direction.DOWN) {
            return;
        }
        BlockPos clicked = event.getPos();
        if (player.position().distanceToSqr(Vec3.atCenterOf(clicked)) > MAX_DISTANCE_SQ) {
            return;
        }
        BlockState state = event.getLevel().getBlockState(clicked);
        double power = climbingPower(player, main, state);
        if (power <= 0.05) {
            return;
        }
        if (event.getLevel() instanceof ServerLevel level) {
            long now = level.getGameTime();
            if (COOLDOWN_UNTIL.getOrDefault(player.getUUID(), 0L) > now) {
                event.setCanceled(true);
                return;
            }
            COOLDOWN_UNTIL.put(player.getUUID(), now + COOLDOWN_TICKS);
        }
        player.setDeltaMovement(0, power, 0);
        player.fallDistance = 0f;
        player.swing(hand, SwingAnimation.DEFAULT, true);
        event.setCanceled(true);
    }

    private static double climbingPower(Player player, ItemStack pick, BlockState state) {
        double base;
        if (state.is(STRONG_SURFACES)) {
            base = STRONG_SURFACE_DEFAULT;
        } else if (state.is(WEAK_SURFACES)) {
            base = WEAK_SURFACE_DEFAULT;
        } else {
            return 0;
        }
        var enchantments = player.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        int efficiency = pick.getEnchantments().getLevel(enchantments.getOrThrow(Enchantments.EFFICIENCY));
        return base + efficiency * EFFICIENCY_MODIFIER;
    }

    private static String slimefunPath(ItemStack stack) {
        return LogicalItemStackBridge.fromItemStack(stack)
                .slimefunId()
                .map(id -> id.path())
                .orElse("");
    }

    private static boolean pathEquals(ItemStack stack, String path) {
        return slimefunPath(stack).equals(path);
    }
}