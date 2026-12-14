package io.github.imazere.slimefun.bridge.world;

import java.util.Objects;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Shared block-break checks for Slimefun tools that destroy extra blocks (explosive tools, area
 * diggers).
 *
 * <p>{@link #tryBreakArea} skips tool-break listener dispatch so {@code onSlimefunBlockBreak} still
 * runs when the player is holding an area tool.
 */
public final class SlimefunBlockBreakHooks {
    private static final ThreadLocal<Boolean> AREA_BREAK = ThreadLocal.withInitial(() -> Boolean.FALSE);

    private SlimefunBlockBreakHooks() {}

    public static boolean isAreaBreak() {
        return Boolean.TRUE.equals(AREA_BREAK.get());
    }

    public static boolean tryBreak(ServerLevel level, BlockPos pos, Player player) {
        return breakAt(level, pos, player, false);
    }

    public static boolean tryBreakArea(ServerLevel level, BlockPos pos, Player player) {
        return breakAt(level, pos, player, true);
    }

    private static boolean breakAt(ServerLevel level, BlockPos pos, Player player, boolean area) {
        Objects.requireNonNull(level, "level");
        Objects.requireNonNull(pos, "pos");
        if (player != null && !canPlayerBreak(player)) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || state.getDestroySpeed(level, pos) < 0) {
            return false;
        }
        if (area) {
            AREA_BREAK.set(Boolean.TRUE);
            try {
                return level.destroyBlock(pos, true, player);
            } finally {
                AREA_BREAK.set(Boolean.FALSE);
            }
        }
        return level.destroyBlock(pos, true, player);
    }

    static boolean canPlayerBreak(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            GameType mode = serverPlayer.gameMode.getGameModeForPlayer();
            return mode != GameType.ADVENTURE && mode != GameType.SPECTATOR;
        }
        return true;
    }
}
