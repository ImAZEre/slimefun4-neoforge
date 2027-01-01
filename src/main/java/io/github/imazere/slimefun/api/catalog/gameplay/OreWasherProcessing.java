package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.machine.MachineLocation;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.recipe.RecipeIngredient;
import io.github.imazere.slimefun.api.recipe.RecipeRegistry;
import io.github.imazere.slimefun.api.recipe.RecipeType;
import io.github.imazere.slimefun.api.recipe.SlimefunRecipe;

/** Shared ore-washer sifted-ore random dust and menu recipe resolution. */
public final class OreWasherProcessing {
    private static final SlimefunItemId SIFTED_ORE = SlimefunItemId.parse("slimefun:sifted_ore");
    private static final SlimefunItemId[] RANDOM_DUSTS = {
        SlimefunItemId.parse("slimefun:iron_dust"),
        SlimefunItemId.parse("slimefun:gold_dust"),
        SlimefunItemId.parse("slimefun:copper_dust"),
        SlimefunItemId.parse("slimefun:tin_dust"),
        SlimefunItemId.parse("slimefun:zinc_dust"),
        SlimefunItemId.parse("slimefun:aluminum_dust"),
        SlimefunItemId.parse("slimefun:magnesium_dust"),
        SlimefunItemId.parse("slimefun:lead_dust"),
        SlimefunItemId.parse("slimefun:silver_dust"),
    };

    private OreWasherProcessing() {}

    public static SlimefunItemId randomDustId() {
        return RANDOM_DUSTS[ThreadLocalRandom.current().nextInt(RANDOM_DUSTS.length)];
    }

    public static SlimefunRecipe randomSiftedWashRecipe(RecipeType type) {
        Objects.requireNonNull(type, "type");
        SlimefunItemId dust = randomDustId();
        return SlimefunRecipe.ofYield(dust, 1, type, RecipeIngredient.ofSlimefun(SIFTED_ORE));
    }

    public static boolean isSiftedOnlyWash(SlimefunRecipe recipe) {
        Objects.requireNonNull(recipe, "recipe");
        if (!recipe.result().path().endsWith("_dust")) {
            return false;
        }
        List<RecipeIngredient> inputs = recipe.ingredients();
        return inputs.size() == 1
                && inputs.get(0).slimefunId().filter(SIFTED_ORE::equals).isPresent();
    }

    public static boolean menuHasOnlySiftedOre(BlockMenu menu) {
        Objects.requireNonNull(menu, "menu");
        boolean any = false;
        for (int slot : MenuProcessing.inputSlotIndices(menu)) {
            LogicalItemStack stack = menu.get(slot);
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.slimefunId().filter(SIFTED_ORE::equals).isEmpty()) {
                return false;
            }
            any = true;
        }
        return any;
    }

    public static Optional<SlimefunRecipe> findMachineRecipe(
            RecipeRegistry recipes, RecipeType type, BlockMenu menu) {
        return findMachineRecipe(recipes, type, menu, null);
    }

    public static Optional<SlimefunRecipe> findMachineRecipe(
            RecipeRegistry recipes, RecipeType type, BlockMenu menu, MachineLocation station) {
        Objects.requireNonNull(recipes, "recipes");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(menu, "menu");
        if (menuHasOnlySiftedOre(menu)) {
            return Optional.of(randomSiftedWashRecipe(type));
        }
        Optional<SlimefunRecipe> matched = MenuProcessing.findRecipe(recipes, type, menu, station);
        if (matched.isPresent() && isSiftedOnlyWash(matched.get())) {
            return Optional.of(randomSiftedWashRecipe(type));
        }
        return matched;
    }

}