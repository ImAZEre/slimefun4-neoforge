package io.github.imazere.slimefun.bridge.world;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Default-allow stand-in for upstream {@code Slimefun.getProtectionManager()}. With no protection addon,
 * upstream allows all interactions including adventure mode; only explicit protection hooks deny.
 */
public final class SlimefunProtectionManager {
    public enum Interaction {
        BREAK_BLOCK,
        INTERACT_ENTITY
    }

    private SlimefunProtectionManager() {}

    public static boolean hasPermission(Player player, Level level, BlockPos pos, Interaction interaction) {
        return hasPermission(player);
    }

    public static boolean hasPermission(Player player, Entity target, Interaction interaction) {
        return hasPermission(player);
    }

    private static boolean hasPermission(Player player) {
        return player instanceof ServerPlayer;
    }
}