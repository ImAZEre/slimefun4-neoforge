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
}
