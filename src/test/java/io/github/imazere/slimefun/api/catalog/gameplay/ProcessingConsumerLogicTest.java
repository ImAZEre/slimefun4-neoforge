package io.github.imazere.slimefun.api.catalog.gameplay;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.energy.EnergyNode;
import io.github.imazere.slimefun.api.energy.EnergyNodeType;
import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.machine.MachineLocation;
import io.github.imazere.slimefun.api.recipe.RecipeType;

class ProcessingConsumerLogicTest {
    @Test
    void craftsSmelteryRecipeAfterCycle() {
        SlimefunApi api = SlimefunApi.createDefault();
        CoreMachineMenus.register(api);
        SlimefunItemId machineId = SlimefunItemId.parse("slimefun:electric_smeltery");
        MachineLocation loc = MachineLocation.of("minecraft:overworld", 3, 64, 3);
        BlockMenu menu = api.menus().create(loc, machineId);
        menu.set(10, LogicalItemStack.ofSlimefun(SlimefunItemId.parse("slimefun:tin_dust"), 2));

        EnergyNode energy = EnergyNode.create(EnergyNodeType.CONSUMER, 512L);
        energy.insert(512L);
        ProcessingConsumerLogic logic = new ProcessingConsumerLogic(
                "electric_smeltery",
                energy,
                10L,
                2,
                api.recipes(),
                RecipeType.SMELTERY,
                () -> Optional.of(menu));

        for (int i = 0; i < 6; i++) {
            logic.tick();
        }
        assertTrue(logic.cycles() >= 1);
        assertTrue(logic.crafted() >= 1);
        assertTrue(menu.get(14).slimefunId().isPresent());
        assertTrue(menu.get(10).count() < 2);
    }

    @Test
    void armorAutoCrafterCraftsChainBoots() {
        SlimefunApi api = SlimefunApi.createDefault();
        CoreMachineMenus.register(api);
        SlimefunItemId machineId = SlimefunItemId.parse("slimefun:armor_auto_crafter");
        MachineLocation loc = MachineLocation.of("minecraft:overworld", 4, 64, 4);
        BlockMenu menu = api.menus().create(loc, machineId);
        int[] grid = {10, 11, 12, 19, 20, 21, 28, 29, 30};
        menu.set(grid[3], LogicalItemStack.ofSlimefun(SlimefunItemId.parse("slimefun:chain"), 1));
        menu.set(grid[5], LogicalItemStack.ofSlimefun(SlimefunItemId.parse("slimefun:chain"), 1));
        menu.set(grid[6], LogicalItemStack.ofSlimefun(SlimefunItemId.parse("slimefun:chain"), 1));
        menu.set(grid[8], LogicalItemStack.ofSlimefun(SlimefunItemId.parse("slimefun:chain"), 1));

        EnergyNode energy = EnergyNode.create(EnergyNodeType.CONSUMER, 512L);
        energy.insert(512L);
        ProcessingConsumerLogic logic = new ProcessingConsumerLogic(
                "armor_auto_crafter",
                energy,
                32L,
                2,
                api.recipes(),
                RecipeType.ARMOR_FORGE,
                () -> Optional.of(menu));

        for (int i = 0; i < 40; i++) {
            logic.tick();
        }
        assertTrue(logic.crafted() >= 1, () -> "crafted=" + logic.crafted());
    }
}
