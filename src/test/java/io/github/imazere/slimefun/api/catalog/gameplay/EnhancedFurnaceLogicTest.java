package io.github.imazere.slimefun.api.catalog.gameplay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.machine.MachineLocation;

class EnhancedFurnaceLogicTest {
    @Test
    void smeltsWithFuelUsingTierSpeed() {
        SlimefunApi api = SlimefunApi.createDefault();
        CoreMachineMenus.register(api);
        SlimefunItemId furnaceId = SlimefunItemId.parse("slimefun:enhanced_furnace");
        MachineLocation loc = MachineLocation.of("minecraft:overworld", 1, 64, 1);
        BlockMenu menu = api.menus().create(loc, furnaceId);

        SlimefunItemId dust = SlimefunItemId.parse("slimefun:aluminum_dust");
        menu.set(10, LogicalItemStack.ofSlimefun(dust, 3));
        menu.set(11, LogicalItemStack.ofSlimefun(SlimefunItemId.parse("slimefun:carbon"), 2));

        EnhancedFurnaceLogic logic = new EnhancedFurnaceLogic(
                "enhanced_furnace", 5, 5, 2, api.recipes(), () -> Optional.of(menu));

        int work = 0;
        for (int i = 0; i < 40; i++) {
            work += logic.tick();
        }
        assertTrue(work > 0);
        assertTrue(logic.cycles() >= 1);
        assertTrue(logic.crafted() >= 1);
        assertEquals(
                SlimefunItemId.parse("slimefun:aluminum_ingot"),
                menu.get(14).slimefunId().orElseThrow());
        assertTrue(menu.get(10).count() < 3);
        assertTrue(logic.cookingTotalTime() > 0);
        assertTrue(logic.litTotalTime() >= 0);
    }
}
