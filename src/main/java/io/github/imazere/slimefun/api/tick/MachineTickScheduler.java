package io.github.imazere.slimefun.api.tick;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Round-robin machine ticker with a shared {@link TickBudget}.
 *
 * <p>Each {@link #runTick()} resets the budget and walks the queue from the previous cursor so
 * machines beyond the budget still get turns on later ticks.
 */
public final class MachineTickScheduler {
    public static final int DEFAULT_BUDGET = 256;

    private final List<TickingMachine> machines = new ArrayList<>();
    private final TickBudget budget;
    private int cursor;

    public MachineTickScheduler() {
        this(DEFAULT_BUDGET);
    }

    public MachineTickScheduler(int budgetCapacity) {
        this.budget = new TickBudget(budgetCapacity);
    }

    public synchronized void register(TickingMachine machine) {
        machines.add(Objects.requireNonNull(machine, "machine"));
    }

    public synchronized boolean unregister(TickingMachine machine) {
        return machines.remove(Objects.requireNonNull(machine, "machine"));
    }

    public synchronized int size() {
        return machines.size();
    }

    public TickBudget budget() {
        return budget;
    }

    /**
     * Runs one scheduler pass. Returns how many machines actually performed work.
     */
    public synchronized int runTick() {
        budget.reset();
        if (machines.isEmpty()) {
            return 0;
        }
        int worked = 0;
        int n = machines.size();
        int start = cursor % n;
        for (int i = 0; i < n; i++) {
            if (!budget.hasRemaining()) {
                cursor = (start + i) % n;
                return worked;
            }
            TickingMachine machine = machines.get((start + i) % n);
            int cost = machine.tick();
            if (cost <= 0) {
                continue;
            }
            int charge = Math.min(Math.max(1, cost), budget.remaining());
            if (!budget.trySpend(charge)) {
                cursor = (start + i) % n;
                return worked;
            }
            worked++;
        }
        cursor = (start + n) % n;
        return worked;
    }
}
