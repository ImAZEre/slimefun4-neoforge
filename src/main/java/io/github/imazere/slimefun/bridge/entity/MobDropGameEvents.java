package io.github.imazere.slimefun.bridge.entity;

import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

import net.minecraft.util.Prediction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.bridge.inventory.LogicalItemStackBridge;

/**
 * Upstream mob-drop sources: iron golem → {@code basic_circuit_board} (75% when player kills).
 */
@EventBusSubscriber(modid = Slimefun.MOD_ID)
public final class MobDropGameEvents {
    private static final SlimefunItemId BASIC_CIRCUIT_BOARD =
            SlimefunItemId.parse("slimefun:basic_circuit_board");

    private MobDropGameEvents() {}

    @SubscribeEvent
    public static void onGolemDeath(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide()) {
            return;
        }
        if (!isIronGolem(event.getEntity().getType())) {
            return;
        }
        if (!(event.getSource().getEntity() instanceof Player killer)) {
            return;
        }
        if (ThreadLocalRandom.current().nextInt(100) >= 75) {
            return;
        }
        ItemStack drop =
                LogicalItemStackBridge.toItemStack(
                        LogicalItemStack.ofSlimefun(BASIC_CIRCUIT_BOARD, 1));
        if (!drop.isEmpty()) {
            killer.drop(drop, false, Prediction.PREDICTED);
        }
    }

    @SubscribeEvent
    public static void onBasicCircuitUse(PlayerInteractEvent.RightClickItem event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        Optional<SlimefunItemId> id =
                LogicalItemStackBridge.fromItemStack(event.getItemStack()).slimefunId();
        if (id.isEmpty() || !BASIC_CIRCUIT_BOARD.equals(id.get())) {
            return;
        }
        event.setCanceled(true);
    }

    private static boolean isIronGolem(net.minecraft.world.entity.EntityType<?> type) {
        Identifier key = BuiltInRegistries.ENTITY_TYPE.getKey(type);
        return key != null && "minecraft:iron_golem".equals(key.toString());
    }

    @SubscribeEvent
    public static void onSteelThrusterBucket(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        if (holdingSteelThruster(event.getEntity()) && event.getItemStack().is(Items.BUCKET)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onSteelThrusterMilk(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        Identifier type = BuiltInRegistries.ENTITY_TYPE.getKey(event.getTarget().getType());
        if (holdingSteelThruster(event.getEntity()) && type != null && "minecraft:cow".equals(type.toString())) {
            event.setCanceled(true);
        }
    }

    private static boolean holdingSteelThruster(Player player) {
        return LogicalItemStackBridge.fromItemStack(player.getMainHandItem())
                        .slimefunId()
                        .map(SlimefunItemId::path)
                        .filter("steel_thruster"::equals)
                        .isPresent()
                || LogicalItemStackBridge.fromItemStack(player.getOffhandItem())
                        .slimefunId()
                        .map(SlimefunItemId::path)
                        .filter("steel_thruster"::equals)
                        .isPresent();
    }

    @SubscribeEvent
    public static void onBasicCircuitBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        Optional<SlimefunItemId> id =
                LogicalItemStackBridge.fromItemStack(event.getItemStack()).slimefunId();
        if (id.isEmpty() || !BASIC_CIRCUIT_BOARD.equals(id.get())) {
            return;
        }
        event.setCanceled(true);
    }
}