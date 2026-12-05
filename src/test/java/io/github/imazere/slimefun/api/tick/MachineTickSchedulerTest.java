package io.github.imazere.slimefun.api.tick;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

class MachineTickSchedulerTest {
    @Test
    void respectsBudgetAndRoundRobins() {
        MachineTickScheduler scheduler = new MachineTickScheduler(3);
        AtomicInteger a = new AtomicInteger();
        AtomicInteger b = new AtomicInteger();
        AtomicInteger c = new AtomicInteger();

        scheduler.register(() -> {
            a.incrementAndGet();
            return 1;
        });
        scheduler.register(() -> {
            b.incrementAndGet();
            return 1;
        });
        scheduler.register(() -> {
            c.incrementAndGet();
            return 1;
        });

        assertEquals(3, scheduler.runTick());
        assertEquals(1, a.get());
        assertEquals(1, b.get());
        assertEquals(1, c.get());

        // Budget of 2 with 3 machines: first tick runs A+B, second resumes at C then wraps to A.
        MachineTickScheduler tight = new MachineTickScheduler(2);
        AtomicInteger total = new AtomicInteger();
        tight.register(() -> {
            total.incrementAndGet();
            return 1;
        });
        tight.register(() -> {
            total.incrementAndGet();
            return 1;
        });
        tight.register(() -> {
            total.incrementAndGet();
            return 1;
        });

        assertEquals(2, tight.runTick());
        assertEquals(2, total.get());
        assertEquals(2, tight.runTick());
        assertEquals(4, total.get());
    }
}
