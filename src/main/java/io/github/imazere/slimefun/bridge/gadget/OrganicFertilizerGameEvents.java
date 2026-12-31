package io.github.imazere.slimefun.bridge.gadget;

import java.util.Optional;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.bridge.inventory.LogicalItemStackBridge;

/** Organic fertilizer right-click accelerates crop age (upstream {@code OrganicFertilizer}). */
@EventBusSubscriber(modid = Slimefun.MOD_ID)
public final class OrganicFertilizerGameEvents {
    private static final Set<String> FERTILIZERS = Set.of(
            "fertilizer",
            "fertilizer_wheat",
            "fertilizer_carrot",
            "fertilizer_potato",
            "fertilizer_seeds",
            "fertilizer_beetroot",
            "fertilizer_melon",
            "fertilizer_apple",
            "fertilizer_sweet_berries",
            "fertilizer_kelp",
            "fertilizer_cocoa",
            "fertilizer_seagrass");

    private OrganicFertilizerGameEvents() {}

    @SubscribeEvent
    public static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        Level level = event.getLevel();
        if (level.isClientSide()) {
            return;
        }
        Player player = event.getEntity();
        ItemStack stack = event.getItemStack();
        Optional<String> path = LogicalItemStackBridge.fromItemStack(stack).slimefunId().map(SlimefunItemId::path);
        if (path.isEmpty() || !FERTILIZERS.contains(path.get())) {
            return;
        }
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof CropBlock crop) {
            int age = state.getValue(CropBlock.AGE);
            if (age < crop.getMaxAge()) {
                level.setBlock(pos, state.setValue(CropBlock.AGE, age + 1), 2);
                stack.shrink(1);
                event.setCanceled(true);
            }
            return;
        }
        if (state.getBlock() instanceof SweetBerryBushBlock bush) {
            int age = state.getValue(SweetBerryBushBlock.AGE);
            if (age < SweetBerryBushBlock.MAX_AGE) {
                level.setBlock(pos, state.setValue(SweetBerryBushBlock.AGE, age + 1), 2);
                stack.shrink(1);
                event.setCanceled(true);
            }
        }
    }
}