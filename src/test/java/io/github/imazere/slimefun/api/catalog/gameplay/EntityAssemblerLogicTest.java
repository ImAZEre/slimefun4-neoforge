package io.github.imazere.slimefun.api.catalog.gameplay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.energy.EnergyNode;
import io.github.imazere.slimefun.api.energy.EnergyNodeType;
import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.inventory.BlockMenuPreset;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.machine.MachineLocation;
import io.github.imazere.slimefun.api.recipe.RecipeIngredient;

class EntityAssemblerLogicTest {
    @Test
    void consumesIngredientsAndSpawns() {
        EnergyNode energy = EnergyNode.create(EnergyNodeType.CONSUMER, 512L);
        energy.insert(512L);
        BlockMenu menu = new BlockMenu(BlockMenuPreset.builder(SlimefunItemId.parse("slimefun:iron_golem_assembler"))
                .title("assembler")
                .rows(3)
                .inputSlots(10, 11)
                .outputSlots(14)
                .build());
        menu.set(10, LogicalItemStack.ofVanilla("minecraft:iron_block", 4));
        menu.set(11, LogicalItemStack.ofVanilla("minecraft:carved_pumpkin", 1));
        MachineLocation loc = MachineLocation.of("minecraft:overworld", 0, 64, 0);
        AtomicReference<String> spawned = new AtomicReference<>();

        EntityAssemblerLogic logic = new EntityAssemblerLogic(
                "iron_golem_assembler",
                energy,
                32L,
                1,
                "minecraft:iron_golem",
                List.of(
                        RecipeIngredient.ofVanilla("minecraft:iron_block", 4),
                        RecipeIngredient.ofVanilla("minecraft:carved_pumpkin")),
                () -> Optional.of(menu),
                () -> loc,
                (origin, entityId) -> {
                    spawned.set(entityId);
                    return true;
                });

        assertEquals(1, logic.tick());
        assertEquals(1, logic.spawned());
        assertEquals("minecraft:iron_golem", spawned.get());
        assertTrue(menu.get(10).isEmpty());
        assertTrue(menu.get(11).isEmpty());
    }

    @Test
    void witherAssemblerConsumesAndSpawns() {
        EnergyNode energy = EnergyNode.create(EnergyNodeType.CONSUMER, 512L);
        energy.insert(512L);
        BlockMenu menu = new BlockMenu(BlockMenuPreset.builder(SlimefunItemId.parse("slimefun:wither_assembler"))
                .title("assembler")
                .rows(3)
                .inputSlots(10, 11)
                .outputSlots(14)
                .build());
        menu.set(10, LogicalItemStack.ofVanilla("minecraft:soul_sand", 4));
        menu.set(11, LogicalItemStack.ofVanilla("minecraft:wither_skeleton_skull", 3));
        AtomicReference<String> spawned = new AtomicReference<>();
        EntityAssemblerLogic logic = new EntityAssemblerLogic(
                "wither_assembler",
                energy,
                32L,
                1,
                "minecraft:wither",
                List.of(
                        RecipeIngredient.ofVanilla("minecraft:soul_sand", 4),
                        RecipeIngredient.ofVanilla("minecraft:wither_skeleton_skull", 3)),
                () -> Optional.of(menu),
                () -> MachineLocation.of("minecraft:overworld", 0, 64, 0),
                (origin, entityId) -> {
                    spawned.set(entityId);
                    return true;
                });
        logic.tick();
        assertEquals(1, logic.spawned());
        assertEquals("minecraft:wither", spawned.get());
    }
}
