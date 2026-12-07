package io.github.imazere.slimefun.bridge.gadget;

import java.util.Optional;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEnchantItemEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.catalog.gameplay.TalismanProc;
import io.github.imazere.slimefun.api.catalog.gameplay.TalismanSpec;
import io.github.imazere.slimefun.bridge.combat.CombatGameEvents;

/**
 * Non-combat talisman procs: block break, sprint, XP, enchant, entity kill.
 */
@EventBusSubscriber(modid = Slimefun.MOD_ID)
public final class TalismanGameEvents {
    private TalismanGameEvents() {}

    @SubscribeEvent
    public static void onBreakBlock(BreakBlockEvent event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        Player player = event.getPlayer();
        BlockState state = event.getState();
        TalismanSpec.Trigger trigger = TalismanSpec.Trigger.BLOCK_BREAK;
        if (state.is(BlockTags.CROPS) || isFarmCrop(state)) {
            trigger = TalismanSpec.Trigger.CROP_HARVEST;
        }
        tryProc(player, trigger);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide() || !player.isSprinting()) {
            return;
        }
        // Throttle: once per second while sprinting.
        if (player.tickCount % 20 != 0) {
            return;
        }
        tryProc(player, TalismanSpec.Trigger.SPRINT);
    }

    @SubscribeEvent
    public static void onExperienceDrop(LivingExperienceDropEvent event) {
        Player attacker = event.getAttackingPlayer();
        if (attacker == null || attacker.level().isClientSide()) {
            return;
        }
        tryProc(attacker, TalismanSpec.Trigger.EXP_GAIN);
    }

    @SubscribeEvent
    public static void onEnchant(PlayerEnchantItemEvent event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) {
            return;
        }
        tryProc(player, TalismanSpec.Trigger.ENCHANT);
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (dead.level().isClientSide()) {
            return;
        }
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) {
            return;
        }
        tryProc(player, TalismanSpec.Trigger.ENTITY_KILL);
    }

    private static void tryProc(Player player, TalismanSpec.Trigger trigger) {
        Optional<TalismanProc.Activation> activation = TalismanProc.tryActivate(
                trigger, CombatGameEvents.collectTalismanIds(player));
        if (activation.isEmpty()) {
            return;
        }
        CombatGameEvents.applyEffects(player, activation.get().effects());
        if (activation.get().consumable()) {
            CombatGameEvents.consumeTalisman(player, activation.get().talismanId());
        }
    }

    private static boolean isFarmCrop(BlockState state) {
        String path = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        return path.contains("wheat")
                || path.contains("carrot")
                || path.contains("potato")
                || path.contains("beetroot")
                || path.contains("nether_wart")
                || path.contains("cocoa");
    }
}
