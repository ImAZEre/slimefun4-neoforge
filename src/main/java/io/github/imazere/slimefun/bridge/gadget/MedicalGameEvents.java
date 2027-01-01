package io.github.imazere.slimefun.bridge.gadget;

import java.util.Optional;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.monster.zombie.ZombieVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.bridge.inventory.LogicalItemStackBridge;
import net.minecraft.util.Prediction;

/** Medical consumables, flask of knowledge, infernal bonemeal, magical zombie pills. */
@EventBusSubscriber(modid = Slimefun.MOD_ID)
public final class MedicalGameEvents {
    private MedicalGameEvents() {}

    @SubscribeEvent
    public static void onUseItem(PlayerInteractEvent.RightClickItem event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        Player player = event.getEntity();
        ItemStack stack = event.getItemStack();
        Optional<String> path = slimefunPath(stack);
        if (path.isEmpty()) {
            return;
        }
        switch (path.get()) {
            case "rag" -> consumeHeal(player, stack, event.getHand(), 4, true);
            case "bandage" -> consumeHeal(player, stack, event.getHand(), 8, true);
            case "splint" -> consumeHeal(player, stack, event.getHand(), 4, false);
            case "vitamins", "medicine" -> consumeHeal(player, stack, event.getHand(), 8, true, true);
            case "flask_of_knowledge" -> fillFlask(player, stack, event.getHand());
            case "filled_flask_of_knowledge" -> throwFilledFlask(player, stack);
            case "magic_sugar" -> {
                stack.shrink(1);
                player.addEffect(new MobEffectInstance(MobEffects.SPEED, 600, 3, true, true));
                event.setCanceled(true);
            }
            case "infernal_bonemeal" -> {
                // handled on block click
            }
            default -> {}
        }
    }

    @SubscribeEvent
    public static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        Player player = event.getEntity();
        ItemStack stack = event.getItemStack();
        Optional<String> path = slimefunPath(stack);
        if (path.isEmpty()) {
            return;
        }
        if ("infernal_bonemeal".equals(path.get())) {
            BlockState state = event.getLevel().getBlockState(event.getPos());
            if (state.is(Blocks.NETHER_WART) && state.getValue(CropBlock.AGE) < CropBlock.MAX_AGE) {
                event.getLevel().setBlock(
                        event.getPos(),
                        state.setValue(CropBlock.AGE, state.getValue(CropBlock.AGE) + 1),
                        2);
                stack.shrink(1);
                event.setCanceled(true);
            }
            return;
        }
    }

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        if (!"magical_zombie_pills".equals(slimefunPath(event.getItemStack()).orElse(""))) {
            return;
        }
        Player player = event.getEntity();
        ItemStack stack = event.getItemStack();
        var target = event.getTarget();
        if (target instanceof ZombieVillager zv && event.getLevel() instanceof ServerLevel level) {
            startZombieVillagerConversion(zv, player);
            stack.shrink(1);
            player.sendSystemMessage(Component.literal("§aThe villager has been cured!"));
            event.setCanceled(true);
        } else if (isEntityPath(target, "zombified_piglin") && event.getLevel() instanceof ServerLevel level) {
            var piglin = BuiltInRegistries.ENTITY_TYPE
                    .getValue(Identifier.parse("minecraft:piglin"))
                    .create(level, EntitySpawnReason.SPAWNER);
            if (piglin != null) {
                piglin.setPos(target.getX(), target.getY(), target.getZ());
                target.discard();
                level.addFreshEntity(piglin);
                stack.shrink(1);
                player.sendSystemMessage(Component.literal("§aThe piglin has been cured!"));
                event.setCanceled(true);
            }
        }
    }

    private static void throwFilledFlask(Player player, ItemStack stack) {
        if (player.experienceLevel < Integer.MAX_VALUE) {
            player.giveExperienceLevels(1);
        }
        stack.shrink(1);
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.sendSystemMessage(Component.literal("§aRestored 1 experience level."));
        }
    }

    private static void fillFlask(Player player, ItemStack stack, InteractionHand hand) {
        if (!(player instanceof ServerPlayer serverPlayer) || player.experienceLevel < 1) {
            return;
        }
        player.giveExperienceLevels(-1);
        ItemStack filled = LogicalItemStackBridge.toItemStack(LogicalItemStack.ofSlimefun(
                SlimefunItemId.parse("slimefun:filled_flask_of_knowledge"), 1));
        stack.shrink(1);
        if (!player.getInventory().add(filled)) {
            player.drop(filled, false, Prediction.PREDICTED);
        }
        serverPlayer.sendSystemMessage(Component.literal("§aStored 1 level in a Flask of Knowledge."));
    }

    private static void consumeHeal(
            Player player, ItemStack stack, InteractionHand hand, float hearts, boolean extinguish) {
        consumeHeal(player, stack, hand, hearts, extinguish, false);
    }

    private static void consumeHeal(
            Player player,
            ItemStack stack,
            InteractionHand hand,
            float hearts,
            boolean extinguish,
            boolean cureAfflictions) {
        if (!(player instanceof LivingEntity living)) {
            return;
        }
        living.heal(hearts);
        if (extinguish) {
            living.clearFire();
        }
        if (cureAfflictions) {
            living.removeEffect(MobEffects.POISON);
            living.removeEffect(MobEffects.WITHER);
        }
        stack.shrink(1);
    }

    private static void startZombieVillagerConversion(ZombieVillager zv, Player player) {
        try {
            var method = ZombieVillager.class.getDeclaredMethod("startConverting", java.util.UUID.class, int.class);
            method.setAccessible(true);
            method.invoke(zv, player.getUUID(), 1);
        } catch (ReflectiveOperationException ex) {
            try {
                var starter = ZombieVillager.class.getDeclaredField("conversionStarter");
                starter.setAccessible(true);
                starter.set(zv, player.getUUID());
                var convertingId = ZombieVillager.class.getDeclaredField("DATA_CONVERTING_ID");
                convertingId.setAccessible(true);
                @SuppressWarnings("unchecked")
                net.minecraft.network.syncher.EntityDataAccessor<Boolean> accessor =
                        (net.minecraft.network.syncher.EntityDataAccessor<Boolean>) convertingId.get(null);
                zv.getEntityData().set(accessor, true);
                zv.setVillagerConversionTime(1);
            } catch (ReflectiveOperationException ignored) {
                // conversion could not start
            }
        }
    }

    private static boolean isEntityPath(net.minecraft.world.entity.Entity entity, String path) {
        Identifier key = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
        return key != null && path.equals(key.getPath());
    }

    private static Optional<String> slimefunPath(ItemStack stack) {
        return LogicalItemStackBridge.fromItemStack(stack).slimefunId().map(SlimefunItemId::path);
    }
}