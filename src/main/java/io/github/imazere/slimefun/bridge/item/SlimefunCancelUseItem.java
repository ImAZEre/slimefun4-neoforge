package io.github.imazere.slimefun.bridge.item;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/**
 * Slimefun items that cancel vanilla item use; gameplay is handled in bridge events
 * ({@link io.github.imazere.slimefun.bridge.gadget.MedicalGameEvents}).
 */
public final class SlimefunCancelUseItem extends Item {
    public SlimefunCancelUseItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        return InteractionResult.FAIL;
    }
}