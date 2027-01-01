package io.github.imazere.slimefun.bridge.world;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;

/**
 * NeoForge stand-in for upstream {@code Slimefun.getProtectionManager()} checks. With no protection
 * addon installed, upstream defaults to allow; adventure and spectator players are denied like
 * typical protection plugins would for break / entity interaction.
 */
public final class SlimefunProtectionManager {
    public enum Interaction {
        BREAK_BLOCK,
        INTERACT_ENTITY
    }

    private SlimefunProtectionManager() {}

    public static boolean hasPermission(Player player, Level level, BlockPos pos, Interaction interaction) {
        return hasPermission(player, interaction);
    }

    public static boolean hasPermission(Player player, Entity target, Interaction interaction) {
        return hasPermission(player, interaction);
    }

    private static boolean hasPermission(Player player, Interaction interaction) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return false;
        }
        GameType mode = serverPlayer.gameMode.getGameModeForPlayer();
        if (mode == GameType.SPECTATOR) {
            return false;
        }
        if (mode == GameType.ADVENTURE) {
            return false;
        }
        return true;
    }
}