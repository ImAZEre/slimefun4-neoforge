package io.github.imazere.slimefun.api.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.energy.EnergyNetwork;
import io.github.imazere.slimefun.api.energy.EnergyNodeType;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.tick.MachineTickScheduler;

class WorldMachineTrackerTest {
    @Test
    void placeRegistersEnergyAndTicker() {
        EnergyNetwork energy = new EnergyNetwork();
        MachineTickScheduler ticker = new MachineTickScheduler();
        WorldMachineTracker tracker = new WorldMachineTracker(energy, ticker);

        SlimefunItemId id = SlimefunItemId.parse("slimefun:test_gen");
        AtomicInteger ticks = new AtomicInteger();
        MachineDefinition definition = MachineDefinition.builder(id)
                .energy(EnergyNodeType.GENERATOR, 100)
                .logic(ctx -> () -> {
                    ctx.requireEnergy().insert(5);
                    ticks.incrementAndGet();
                    return 1;
                })
                .build();

        MachineLocation location = MachineLocation.of("minecraft:overworld", 1, 64, -3);
        PlacedMachine placed = tracker.place(definition, location);

        assertEquals(1, tracker.size());
        assertEquals(1, energy.nodeCount());
        assertEquals(1, ticker.size());
        assertTrue(placed.energy().isPresent());
        assertEquals(0, placed.energy().orElseThrow().stored());

        assertEquals(1, ticker.runTick());
        assertEquals(1, ticks.get());
        assertEquals(5, placed.energy().orElseThrow().stored());
    }

    @Test
    void removeUnregistersEnergyAndTicker() {
        EnergyNetwork energy = new EnergyNetwork();
        MachineTickScheduler ticker = new MachineTickScheduler();
        WorldMachineTracker tracker = new WorldMachineTracker(energy, ticker);

        SlimefunItemId id = SlimefunItemId.parse("slimefun:test_consumer");
        MachineDefinition definition = MachineDefinition.builder(id)
                .energy(EnergyNodeType.CONSUMER, 50)
                .logic(ctx -> () -> 1)
                .build();
        MachineLocation location = MachineLocation.of("dim@0,0,0");

        tracker.place(definition, location);
        assertTrue(tracker.remove(location));
        assertEquals(0, tracker.size());
        assertEquals(0, energy.nodeCount());
        assertEquals(0, ticker.size());
        assertFalse(tracker.remove(location));
    }

    @Test
    void placeRestoresEnergyIdAndStored() {
        EnergyNetwork energy = new EnergyNetwork();
        MachineTickScheduler ticker = new MachineTickScheduler();
        WorldMachineTracker tracker = new WorldMachineTracker(energy, ticker);

        UUID energyId = UUID.fromString("11111111-1111-1111-1111-111111111111");
        MachineDefinition definition = MachineDefinition.builder(SlimefunItemId.parse("slimefun:cap"))
                .energy(EnergyNodeType.CAPACITOR, 200)
                .build();

        PlacedMachine placed =
                tracker.place(definition, MachineLocation.of("a@1,2,3"), energyId, 75);
        assertEquals(energyId, placed.energyId().orElseThrow());
        assertEquals(75, placed.energy().orElseThrow().stored());
    }

    @Test
    void duplicatePlaceRejected() {
        EnergyNetwork energy = new EnergyNetwork();
        MachineTickScheduler ticker = new MachineTickScheduler();
        WorldMachineTracker tracker = new WorldMachineTracker(energy, ticker);
        MachineDefinition definition = MachineDefinition.builder(SlimefunItemId.parse("slimefun:x"))
                .energy(EnergyNodeType.CONNECTOR, 0)
                .build();
        MachineLocation location = MachineLocation.of("here");
        tracker.place(definition, location);
        assertThrows(IllegalStateException.class, () -> tracker.place(definition, location));
    }

    @Test
    void placeAutoLinksAdjacentEnergyNodes() {
        EnergyNetwork energy = new EnergyNetwork();
        MachineTickScheduler ticker = new MachineTickScheduler();
        WorldMachineTracker tracker = new WorldMachineTracker(energy, ticker);

        MachineDefinition generator = MachineDefinition.builder(SlimefunItemId.parse("slimefun:gen"))
                .energy(EnergyNodeType.GENERATOR, 100)
                .build();
        MachineDefinition connector = MachineDefinition.builder(SlimefunItemId.parse("slimefun:cable"))
                .energy(EnergyNodeType.CONNECTOR, 0)
                .build();
        MachineDefinition consumer = MachineDefinition.builder(SlimefunItemId.parse("slimefun:use"))
                .energy(EnergyNodeType.CONSUMER, 50)
                .build();

        PlacedMachine gen =
                tracker.place(generator, MachineLocation.of("minecraft:overworld", 0, 64, 0));
        PlacedMachine mid =
                tracker.place(connector, MachineLocation.of("minecraft:overworld", 1, 64, 0));
        PlacedMachine sink =
                tracker.place(consumer, MachineLocation.of("minecraft:overworld", 2, 64, 0));

        assertTrue(energy.areConnected(gen.energyId().orElseThrow(), mid.energyId().orElseThrow()));
        assertTrue(energy.areConnected(mid.energyId().orElseThrow(), sink.energyId().orElseThrow()));
        assertTrue(energy.hasPath(gen.energyId().orElseThrow(), sink.energyId().orElseThrow()));

        gen.energy().orElseThrow().insert(30);
        assertEquals(30 - EnergyNetwork.LOSS_PER_HOP, energy.distribute(30));
        assertEquals(30 - EnergyNetwork.LOSS_PER_HOP, sink.energy().orElseThrow().stored());
    }
}
