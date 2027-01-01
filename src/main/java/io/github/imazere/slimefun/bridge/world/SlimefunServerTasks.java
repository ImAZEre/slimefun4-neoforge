package io.github.imazere.slimefun.bridge.world;

import java.util.concurrent.ConcurrentLinkedQueue;

import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import io.github.imazere.slimefun.Slimefun;

/** Deferred work on the server tick clock (upstream Slimefun {@code runSync(ticks)}). */
@EventBusSubscriber(modid = Slimefun.MOD_ID)
public final class SlimefunServerTasks {
    private record DelayedTask(long runAtTick, Runnable task) {}

    private static final ConcurrentLinkedQueue<DelayedTask> QUEUE = new ConcurrentLinkedQueue<>();

    private SlimefunServerTasks() {}

    public static void runAfterTicks(ServerLevel level, int ticks, Runnable task) {
        if (ticks <= 0) {
            level.getServer().execute(task);
            return;
        }
        long runAt = level.getServer().getTickCount() + ticks;
        QUEUE.add(new DelayedTask(runAt, task));
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        long now = event.getServer().getTickCount();
        while (true) {
            DelayedTask head = QUEUE.peek();
            if (head == null || head.runAtTick() > now) {
                break;
            }
            QUEUE.poll();
            event.getServer().execute(head.task());
        }
    }
}