package io.github.imazere.slimefun.api.catalog.gameplay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.energy.EnergyNode;
import io.github.imazere.slimefun.api.energy.EnergyNodeType;
import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.inventory.BlockMenuPreset;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.machine.MachineLocation;

class ProduceCollectorLogicTest {
    @Test
    void milksCowWhenBucketPresent() {
        EnergyNode energy = EnergyNode.create(EnergyNodeType.CONSUMER, 256L);
        energy.insert(256L);
        BlockMenu menu = new BlockMenu(BlockMenuPreset.builder(SlimefunItemId.parse("slimefun:produce_collector"))
                .title("produce")
                .rows(3)
                .inputSlots(10)
                .outputSlots(14)
                .build());
        menu.set(10, LogicalItemStack.ofVanilla("minecraft:bucket", 1));
        MachineLocation loc = MachineLocation.of("minecraft:overworld", 0, 64, 0);
        AtomicBoolean probed = new AtomicBoolean(false);

        ProduceCollectorLogic logic = new ProduceCollectorLogic(
                "produce_collector",
                energy,
                16L,
                1,
                2,
                () -> Optional.of(menu),
                () -> loc,
                (origin, radius, kind) -> {
                    probed.set(true);
                    return kind == ProduceCollectorLogic.ProduceKind.MILK;
                });

        assertEquals(1, logic.tick());
        assertEquals(1, logic.collected());
        assertTrue(probed.get());
        assertTrue(menu.get(10).isEmpty());
        assertEquals("minecraft:milk_bucket", menu.get(14).vanillaItemId().orElse(""));
    }

    @Test
    void skipsWhenNoAnimalNearby() {
        EnergyNode energy = EnergyNode.create(EnergyNodeType.CONSUMER, 256L);
        energy.insert(256L);
        BlockMenu menu = new BlockMenu(BlockMenuPreset.builder(SlimefunItemId.parse("slimefun:produce_collector"))
                .title("produce")
                .rows(3)
                .inputSlots(10)
                .outputSlots(14)
                .build());
        menu.set(10, LogicalItemStack.ofVanilla("minecraft:bucket", 1));
        MachineLocation loc = MachineLocation.of("minecraft:overworld", 0, 64, 0);

        ProduceCollectorLogic logic = new ProduceCollectorLogic(
                "produce_collector",
                energy,
                16L,
                1,
                2,
                () -> Optional.of(menu),
                () -> loc,
                (origin, radius, kind) -> false);

        assertEquals(1, logic.tick());
        assertEquals(0, logic.collected());
        assertEquals("minecraft:bucket", menu.get(10).vanillaItemId().orElse(""));
        assertTrue(menu.get(14).isEmpty());
    }
}
