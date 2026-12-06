package io.github.imazere.slimefun.bridge.gadget;

import java.util.Optional;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.catalog.gameplay.TalismanProc;
import io.github.imazere.slimefun.api.catalog.gameplay.TalismanSpec;
import io.github.imazere.slimefun.bridge.combat.CombatGameEvents;

/**
 * Non-combat talisman procs (miner / farmer / caveman / anvil) on block break.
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
