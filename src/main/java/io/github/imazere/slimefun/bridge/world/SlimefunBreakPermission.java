package io.github.imazere.slimefun.bridge.world;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Gold pans consult upstream {@link SlimefunProtectionManager} {@code BREAK_BLOCK}. */
public final class SlimefunBreakPermission {
    private SlimefunBreakPermission() {}

    public static boolean mayBreakBlockForToolUse(Player player, Level level, BlockPos pos) {
        return SlimefunProtectionManager.hasPermission(
                player, level, pos, SlimefunProtectionManager.Interaction.BREAK_BLOCK);
    }
}