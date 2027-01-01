package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import io.github.imazere.slimefun.api.energy.EnergyNode;
import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.machine.MachineLocation;
import io.github.imazere.slimefun.api.recipe.RecipeRegistry;
import io.github.imazere.slimefun.api.recipe.RecipeType;
import io.github.imazere.slimefun.api.recipe.SlimefunRecipe;
import io.github.imazere.slimefun.api.tick.TickingMachine;

/**
 * Electric consumer that completes a work cycle by matching + consuming a menu recipe when one is
 * available (otherwise energy is still drawn while waiting for inputs).
 */
public final class ProcessingConsumerLogic implements TickingMachine {
    private final String name;
    private final EnergyNode energy;
    private final long energyPerTick;
    private final int ticksPerCycle;
    private final RecipeRegistry recipes;
    private final RecipeType recipeType;
    private final Supplier<Optional<BlockMenu>> menu;
    private final Supplier<MachineLocation> location;
    private int progress;
    private int cycles;
    private int crafted;

    public ProcessingConsumerLogic(
            String name,
            EnergyNode energy,
            long energyPerTick,
            int ticksPerCycle,
            RecipeRegistry recipes,
            RecipeType recipeType,
            Supplier<Optional<BlockMenu>> menu) {
        this(name, energy, energyPerTick, ticksPerCycle, recipes, recipeType, menu, () -> null);
    }

    public ProcessingConsumerLogic(
            String name,
            EnergyNode energy,
            long energyPerTick,
            int ticksPerCycle,
            RecipeRegistry recipes,
            RecipeType recipeType,
            Supplier<Optional<BlockMenu>> menu,
            Supplier<MachineLocation> location) {
        this.name = Objects.requireNonNull(name, "name");
        this.energy = Objects.requireNonNull(energy, "energy");
        this.energyPerTick = energyPerTick;
        this.ticksPerCycle = Math.max(1, ticksPerCycle);
        this.recipes = Objects.requireNonNull(recipes, "recipes");
        this.recipeType = Objects.requireNonNull(recipeType, "recipeType");
        this.menu = Objects.requireNonNull(menu, "menu");
        this.location = Objects.requireNonNull(location, "location");
    }

    public String name() {
        return name;
    }

    public EnergyNode energy() {
        return energy;
    }

    public int cycles() {
        return cycles;
    }

    public int crafted() {
        return crafted;
    }

    public RecipeType recipeType() {
        return recipeType;
    }

    @Override
    public int tick() {
        if (energy.extract(energyPerTick) < energyPerTick) {
            return 0;
        }
        progress++;
        if (progress < ticksPerCycle) {
            return 1;
        }
        progress = 0;
        cycles++;
        Optional<BlockMenu> live = menu.get();
        if (live.isEmpty()) {
            return 1;
        }
        MachineLocation station = location.get();
        Optional<SlimefunRecipe> recipe = OrganicFoodRecipeLogic.findMachineRecipe(
                        recipes, recipeType, live.get(), station)
                .or(() -> OreWasherProcessing.findMachineRecipe(recipes, recipeType, live.get(), station));
        if (recipe.isPresent()
                && MenuProcessing.consumeAndProduce(live.get(), recipe.get(), recipe.get().resultCount())) {
            crafted++;
        }
        return 1;
    }
}
