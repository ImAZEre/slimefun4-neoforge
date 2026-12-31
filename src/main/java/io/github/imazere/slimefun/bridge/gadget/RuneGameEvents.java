package io.github.imazere.slimefun.bridge.gadget;

import java.util.Optional;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.bridge.inventory.LogicalItemStackBridge;

/** Right-click rune items: short buff mirroring upstream altar rune activation. */
@EventBusSubscriber(modid = Slimefun.MOD_ID)
public final class RuneGameEvents {
    private RuneGameEvents() {}

    @SubscribeEvent
    public static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) {
            return;
        }
        ItemStack stack = event.getItemStack();
        Optional<SlimefunItemId> id = LogicalItemStackBridge.fromItemStack(stack).slimefunId();
        if (id.isEmpty()) {
            return;
        }
        String path = id.get().path();
        if (!path.startsWith("ancient_rune_")) {
            return;
        }
        BlockPos pos = event.getPos();
        BlockState state = player.level().getBlockState(pos);
        if (state.getBlock() instanceof CropBlock crop) {
            int max = crop.getMaxAge();
            if (crop.getAge(state) < max) {
                player.level().setBlock(pos, crop.getStateForAge(max), 3);
            }
        }
        applyBuff(player, path);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onUse(PlayerInteractEvent.RightClickItem event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) {
            return;
        }
        ItemStack stack = event.getItemStack();
        Optional<SlimefunItemId> id = LogicalItemStackBridge.fromItemStack(stack).slimefunId();
        if (id.isEmpty()) {
            return;
        }
        String path = id.get().path();
        if (!path.startsWith("ancient_rune_") && !"blank_rune".equals(path)) {
            return;
        }
        applyBuff(player, path);
        event.setCanceled(true);
    }

    private static void applyBuff(Player player, String path) {
        if (path.contains("fire")) {
            player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 200, 0, true, false));
        } else if (path.contains("water")) {
            player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 200, 0, true, false));
        } else if (path.contains("air")) {
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 160, 0, true, false));
        } else if (!"blank_rune".equals(path)) {
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0, true, false));
        }
    }
}