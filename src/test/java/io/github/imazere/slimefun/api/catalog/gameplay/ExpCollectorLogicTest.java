package io.github.imazere.slimefun.api.catalog.gameplay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.energy.EnergyNode;
import io.github.imazere.slimefun.api.energy.EnergyNodeType;
import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.inventory.BlockMenuPreset;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.machine.MachineLocation;

class ExpCollectorLogicTest {
    @Test
    void vacuumsOrbsAndEmitsFilledFlask() {
        EnergyNode energy = EnergyNode.create(EnergyNodeType.CONSUMER, 1024L);
        energy.insert(1024L);
        BlockMenu menu = new BlockMenu(BlockMenuPreset.builder(SlimefunItemId.parse("slimefun:xp_collector"))
                .title("xp")
                .rows(3)
                .outputSlots(12, 13, 14)
                .build());
        MachineLocation loc = MachineLocation.of("minecraft:overworld", 0, 64, 0);
        AtomicInteger vacuumCalls = new AtomicInteger();

        ExpCollectorLogic logic = new ExpCollectorLogic(
                "xp_collector",
                energy,
                10L,
                4,
                () -> Optional.of(menu),
                () -> loc,
                (origin, radius) -> {
                    vacuumCalls.incrementAndGet();
                    return 10;
                });

        assertEquals(1, logic.tick());
        assertEquals(1, vacuumCalls.get());
        assertEquals(1, logic.orbsVacuumed());
        assertEquals(1, logic.flasksEmitted());
        assertEquals(0, logic.storedExp());
        assertEquals(
                "slimefun:filled_flask_of_knowledge",
                menu.get(12).slimefunId().map(SlimefunItemId::toString).orElse(""));
        assertEquals(1014L, energy.stored());
    }

    @Test
    void banksPartialXpUntilFlaskThreshold() {
        EnergyNode energy = EnergyNode.create(EnergyNodeType.CONSUMER, 1024L);
        energy.insert(1024L);
        BlockMenu menu = new BlockMenu(BlockMenuPreset.builder(SlimefunItemId.parse("slimefun:xp_collector"))
                .title("xp")
                .rows(3)
                .outputSlots(12, 13, 14)
                .build());
        MachineLocation loc = MachineLocation.of("minecraft:overworld", 0, 64, 0);

        ExpCollectorLogic logic = new ExpCollectorLogic(
                "xp_collector",
                energy,
                10L,
                4,
                () -> Optional.of(menu),
                () -> loc,
                (origin, radius) -> 7);

        assertEquals(1, logic.tick());
        assertEquals(7, logic.storedExp());
        assertEquals(0, logic.flasksEmitted());
        assertTrue(menu.get(12).isEmpty());
    }
}
