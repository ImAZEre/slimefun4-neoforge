package io.github.imazere.slimefun.api.catalog.gameplay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.inventory.BlockMenuPreset;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.inventory.MenuSlotRole;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.recipe.RecipeIngredient;
import io.github.imazere.slimefun.api.recipe.RecipeType;
import io.github.imazere.slimefun.api.recipe.SlimefunRecipe;

class MenuProcessingTest {
    @Test
    void consumeAndProduceSmeltsDust() {
        SlimefunItemId machine = SlimefunItemId.parse("slimefun:test_smelter");
        SlimefunItemId dust = SlimefunItemId.parse("slimefun:aluminum_dust");
        SlimefunItemId ingot = SlimefunItemId.parse("slimefun:aluminum_ingot");
        BlockMenu menu = new BlockMenu(BlockMenuPreset.builder(machine)
                .title("Test")
                .rows(3)
                .inputSlots(10, 11, 12)
                .outputSlots(14, 15, 16)
                .slot(13, MenuSlotRole.DECORATION)
                .build());
        menu.set(10, LogicalItemStack.ofSlimefun(dust, 2));

        SlimefunRecipe recipe = SlimefunRecipe.ofIngredients(
                ingot, RecipeType.SMELTERY, RecipeIngredient.ofSlimefun(dust));
        assertTrue(MenuProcessing.consumeAndProduce(menu, recipe, 1));
        assertEquals(1, menu.get(10).count());
        assertEquals(ingot, menu.get(14).slimefunId().orElseThrow());
        assertEquals(1, menu.get(14).count());
    }

    @Test
    void transferStacksMovesBetweenMenus() {
        SlimefunItemId a = SlimefunItemId.parse("slimefun:cargo_a");
        SlimefunItemId b = SlimefunItemId.parse("slimefun:cargo_b");
        SlimefunItemId item = SlimefunItemId.parse("slimefun:aluminum_ingot");
        BlockMenu from = ioMenu(a);
        BlockMenu to = ioMenu(b);
        from.set(14, LogicalItemStack.ofSlimefun(item, 8));
        int moved = MenuProcessing.transferStacks(from, to, 5);
        assertEquals(5, moved);
        assertEquals(3, from.get(14).count());
        assertEquals(5, to.get(10).count());
    }

    @Test
    void transferStacksMatchingHonoursWhitelist() {
        SlimefunItemId a = SlimefunItemId.parse("slimefun:cargo_a");
        SlimefunItemId b = SlimefunItemId.parse("slimefun:cargo_b");
        SlimefunItemId aluminum = SlimefunItemId.parse("slimefun:aluminum_ingot");
        SlimefunItemId copper = SlimefunItemId.parse("slimefun:copper_ingot");
        BlockMenu from = ioMenu(a);
        BlockMenu to = ioMenu(b);
        from.set(14, LogicalItemStack.ofSlimefun(aluminum, 8));
        int blocked = MenuProcessing.transferStacksMatching(
                from, to, 5, List.of(LogicalItemStack.ofSlimefun(copper, 1)));
        assertEquals(0, blocked);
        assertEquals(8, from.get(14).count());
        int moved = MenuProcessing.transferStacksMatching(
                from, to, 5, List.of(LogicalItemStack.ofSlimefun(aluminum, 1)));
        assertEquals(5, moved);
        assertEquals(3, from.get(14).count());
        assertEquals(5, to.get(10).count());
    }

    @Test
    void filterTemplatesUsesLastInputSlot() {
        BlockMenu menu = ioMenu(SlimefunItemId.parse("slimefun:cargo_node_output"));
        assertTrue(MenuProcessing.filterTemplates(menu).isEmpty());
        menu.set(12, LogicalItemStack.ofSlimefun(SlimefunItemId.parse("slimefun:aluminum_ingot"), 1));
        assertEquals(1, MenuProcessing.filterTemplates(menu).size());
    }

    private static BlockMenu ioMenu(SlimefunItemId id) {
        return new BlockMenu(BlockMenuPreset.builder(id)
                .title(id.path())
                .rows(3)
                .inputSlots(10, 11, 12)
                .outputSlots(14, 15, 16)
                .slot(13, MenuSlotRole.DECORATION)
                .build());
    }
}
