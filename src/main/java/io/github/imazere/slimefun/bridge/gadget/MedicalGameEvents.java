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
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.bridge.inventory.LogicalItemStackBridge;
import io.github.imazere.slimefun.bridge.world.SlimefunBlockInteraction;
import io.github.imazere.slimefun.bridge.world.SlimefunProtectionManager;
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
            case "rag" -> {
                if (!needsBurnOrWoundHeal(player)) {
                    return;
                }
                consumeHeal(player, stack, event.getHand(), 4, true);
                event.setCanceled(true);
            }
            case "bandage" -> {
                if (!needsBurnOrWoundHeal(player)) {
                    return;
                }
                consumeHeal(player, stack, event.getHand(), 8, true);
                event.setCanceled(true);
            }
            case "splint" -> {
                if (!splintAllowed(player)) {
                    return;
                }
                consumeHeal(player, stack, event.getHand(), 4, false);
                event.setCanceled(true);
            }
            case "vitamins" -> {
                consumeHeal(player, stack, event.getHand(), 8, true, true);
                event.setCanceled(true);
            }
            case "flask_of_knowledge" -> {
                event.setCanceled(true);
                if (player.experienceLevel >= 1) {
                    fillFlask(player, stack, event.getHand());
                }
            }
            case "filled_flask_of_knowledge" -> {
                throwFilledFlask(player, stack, event.getHand());
                event.setCanceled(true);
            }
            case "heavy_cream" -> {
                event.setCanceled(true);
            }
            case "magic_sugar" -> {
                if (!player.isCreative()) {
                    stack.shrink(1);
                }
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
        if ("magic_sugar".equals(path.get())) {
            var state = event.getLevel().getBlockState(event.getPos());
            if (state.is(Blocks.DISPENSER) || state.is(Blocks.ENCHANTING_TABLE)) {
                return;
            }
        }
        if ("heavy_cream".equals(path.get()) && !clickedInteractableBlock(event)) {
            event.setCanceled(true);
            return;
        }
        if ("flask_of_knowledge".equals(path.get())) {
            event.setCanceled(true);
            if (!clickedInteractableBlock(event) && player.experienceLevel >= 1) {
                fillFlask(player, stack, event.getHand());
            }
            return;
        }
        if ("infernal_bonemeal".equals(path.get())) {
            BlockState state = event.getLevel().getBlockState(event.getPos());
            if (state.is(Blocks.NETHER_WART)) {
                int age = state.getValue(NetherWartBlock.AGE);
                if (age >= NetherWartBlock.MAX_AGE) {
                    event.setCanceled(true);
                    return;
                }
                event.getLevel().setBlock(
                        event.getPos(),
                        state.setValue(NetherWartBlock.AGE, NetherWartBlock.MAX_AGE),
                        2);
                if (!player.isCreative()) {
                    stack.shrink(1);
                }
                var level = event.getLevel();
                level.playSound(
                        null,
                        event.getPos(),
                        Blocks.REDSTONE_BLOCK.defaultBlockState().getSoundType().getStepSound(),
                        net.minecraft.sounds.SoundSource.BLOCKS,
                        1.0f,
                        1.0f);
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
        var target = event.getTarget();
        if (!SlimefunProtectionManager.hasPermission(
                player, target, SlimefunProtectionManager.Interaction.INTERACT_ENTITY)) {
            return;
        }
        ItemStack stack = event.getItemStack();
        if (target instanceof ZombieVillager zv && event.getLevel() instanceof ServerLevel level) {
            startZombieVillagerConversion(zv, player);
            level.playSound(
                    null,
                    zv.blockPosition(),
                    net.minecraft.sounds.SoundEvents.ZOMBIE_VILLAGER_CONVERTED,
                    net.minecraft.sounds.SoundSource.NEUTRAL,
                    1f,
                    1f);
            if (!player.isCreative()) {
                stack.shrink(1);
            }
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
                if (!player.isCreative()) {
                    stack.shrink(1);
                }
                player.sendSystemMessage(Component.literal("§aThe piglin has been cured!"));
                event.setCanceled(true);
            }
        }
    }

    private static void throwFilledFlask(Player player, ItemStack stack, InteractionHand hand) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        if (!(stack.getItem() instanceof net.minecraft.world.item.ExperienceBottleItem)) {
            return;
        }
        stack.shrink(1);
        var type = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse("minecraft:experience_bottle"));
        if (type == null) {
            return;
        }
        var projectile = type.create(level, EntitySpawnReason.SPAWN_ITEM_USE);
        if (projectile == null) {
            return;
        }
        projectile.setPos(player.getX(), player.getEyeY() - 0.1, player.getZ());
        if (projectile
                instanceof net.minecraft.world.entity.projectile.ThrowableProjectile thrown) {
            thrown.shootFromRotation(player, player.getXRot(), player.getYRot(), -20.0f, 0.7f, 1.0f);
        }
        level.addFreshEntity(projectile);
        level.playSound(
                null,
                player.blockPosition(),
                net.minecraft.sounds.SoundEvents.EXPERIENCE_BOTTLE_THROW,
                net.minecraft.sounds.SoundSource.PLAYERS,
                0.5f,
                0.4f / (level.getRandom().nextFloat() * 0.4f + 0.8f));
    }

    private static boolean clickedInteractableBlock(PlayerInteractEvent.RightClickBlock event) {
        BlockState state = event.getLevel().getBlockState(event.getPos());
        return SlimefunBlockInteraction.isInteractable(event.getLevel(), event.getPos(), state);
    }

    private static boolean splintAllowed(Player player) {
        return player.isOnFire() || player.getHealth() < player.getMaxHealth();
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
        serverPlayer.level().playSound(
                null,
                serverPlayer.blockPosition(),
                net.minecraft.sounds.SoundEvents.EXPERIENCE_ORB_PICKUP,
                net.minecraft.sounds.SoundSource.PLAYERS,
                1f,
                0.5f);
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
            living.removeEffect(MobEffects.SLOWNESS);
            living.removeEffect(MobEffects.MINING_FATIGUE);
            living.removeEffect(MobEffects.WEAKNESS);
            living.removeEffect(MobEffects.NAUSEA);
            living.removeEffect(MobEffects.BLINDNESS);
            living.removeEffect(MobEffects.BAD_OMEN);
            if (living instanceof Player cured) {
                RadiationGameEvents.clearExposure(cured);
            }
        }
        stack.shrink(1);
    }

    private static boolean needsBurnOrWoundHeal(Player player) {
        return player.isOnFire() || player.getHealth() < player.getMaxHealth();
    }

    private static void startZombieVillagerConversion(ZombieVillager zv, Player player) {
        try {
            var method =
                    ZombieVillager.class.getDeclaredMethod("startConverting", java.util.UUID.class, int.class);
            method.setAccessible(true);
            method.invoke(zv, player.getUUID(), 1);
            return;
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