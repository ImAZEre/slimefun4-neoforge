package io.github.imazere.slimefun.bridge.world;

import net.minecraft.server.level.ServerLevel;

/** Deferred work on the server thread, matching upstream Slimefun {@code runSync(delay)} rituals. */
public final class SlimefunServerTasks {
    private SlimefunServerTasks() {}

    public static void runAfterTicks(ServerLevel level, int ticks, Runnable task) {
        if (ticks <= 0) {
            level.getServer().execute(task);
            return;
        }
        level.getServer().execute(() -> runAfterTicks(level, ticks - 1, task));
    }
}