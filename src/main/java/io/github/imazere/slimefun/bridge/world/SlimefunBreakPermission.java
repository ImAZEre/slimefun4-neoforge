package io.github.imazere.slimefun.bridge.world;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;

/**
 * Upstream gold pans require {@code ProtectionManager} {@code BREAK_BLOCK}; without a protection
 * plugin that maps to survival break permission at the target block.
 */
public final class SlimefunBreakPermission {
    private SlimefunBreakPermission() {}

    public static boolean mayBreakBlockForToolUse(Player player, Level level, BlockPos pos) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return false;
        }
        if (serverPlayer.gameMode.getGameModeForPlayer() == GameType.ADVENTURE) {
            return false;
        }
        return !serverPlayer.blockActionRestricted(level, pos, GameType.SURVIVAL);
    }
}