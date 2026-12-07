package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;

import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.recipe.RecipeRegistry;
import io.github.imazere.slimefun.api.recipe.RecipeType;
import io.github.imazere.slimefun.api.recipe.SlimefunRecipe;
import io.github.imazere.slimefun.api.tick.TickingMachine;

/**
 * Logical enhanced-furnace ticker mirroring upstream {@code EnhancedFurnace} tiers.
 *
 * <p>Upstream accelerates a vanilla furnace BE cook bar; this port uses the machine menu +
 * {@link RecipeType#SMELTERY} recipes as the NeoForge-side bridge (same speed / fuel / fortune
 * constructor args from {@code SlimefunItemSetup}). Slot 10 = smelting input, 11 = fuel, 14 =
 * result. Exposes AbstractFurnace-shaped cook/burn progress for BE data-slot bridging.
 *
 * <p>Full {@code AbstractFurnaceBlockEntity} subclass + vanilla recipe book remains skipped: UX
 * gain is low versus duplicating MachineBlockEntity inventory/tick ownership for SMELTERY-only
 * crafts. See {@code MachineFurnaceMenu}.
 */
public final class EnhancedFurnaceLogic implements TickingMachine, FurnaceCookState {
    private static final int BASE_COOK_TICKS = 20;
    private static final int BASE_FUEL_BURN = 8;
    private static final int SMELT_SLOT = 10;
    private static final int FUEL_SLOT = 11;

    private final String name;
    private final int processingSpeed;
    private final int fuelEfficiency;
    private final int fortuneLevel;
    private final RecipeRegistry recipes;
    private final Supplier<Optional<BlockMenu>> menu;
    private int progress;
    private int burnRemaining;
    private int burnDuration;
    private int cycles;
    private int crafted;

    /**
     * @param processingSpeed setup ctor speed (1+)
     * @param fuelEfficiency setup ctor efficiency (1+)
     * @param fortuneLevel setup ctor fortune (1+)
     */
    public EnhancedFurnaceLogic(
            String name,
            int processingSpeed,
            int fuelEfficiency,
            int fortuneLevel,
            RecipeRegistry recipes,
            Supplier<Optional<BlockMenu>> menu) {
        this.name = Objects.requireNonNull(name, "name");
        this.processingSpeed = Math.max(1, processingSpeed);
        this.fuelEfficiency = Math.max(1, fuelEfficiency);
        this.fortuneLevel = Math.max(1, fortuneLevel);
        this.recipes = Objects.requireNonNull(recipes, "recipes");
        this.menu = Objects.requireNonNull(menu, "menu");
    }

    public String name() {
        return name;
    }

    public int processingSpeed() {
        return processingSpeed;
    }

    public int fuelEfficiency() {
        return fuelEfficiency;
    }

    public int fortuneLevel() {
        return fortuneLevel;
    }

    public int cycles() {
        return cycles;
    }

    public int crafted() {
        return crafted;
    }

    public int burnRemaining() {
        return burnRemaining;
    }

    public int burnDuration() {
        return burnDuration;
    }

    public int progress() {
        return progress;
    }

    @Override
    public int litTimeRemaining() {
        return burnRemaining;
    }

    @Override
    public int litTotalTime() {
        return Math.max(burnDuration, burnRemaining);
    }

    @Override
    public int cookingTimer() {
        return progress;
    }

    @Override
    public int cookingTotalTime() {
        return BASE_COOK_TICKS;
    }

    /** Upstream {@code getRandomOutputAmount()} with setup fortune before {@code -1} adjust. */
    public int randomOutputAmount() {
        int storedFortune = Math.max(0, fortuneLevel - 1);
        int bonus = ThreadLocalRandom.current().nextInt(storedFortune + 2);
        return 1 + bonus;
    }

    @Override
    public int tick() {
        Optional<BlockMenu> live = menu.get();
        if (live.isEmpty()) {
            return 0;
        }
        BlockMenu blockMenu = live.get();
        Optional<SlimefunRecipe> recipe = findSmeltRecipe(blockMenu);
        if (recipe.isEmpty()) {
            progress = 0;
            return 0;
        }
        if (burnRemaining <= 0 && !ignite(blockMenu)) {
            progress = 0;
            return 0;
        }
        burnRemaining--;
        progress += processingSpeed;
        if (progress < BASE_COOK_TICKS) {
            return 1;
        }
        progress = 0;
        cycles++;
        int amount = Math.min(64, randomOutputAmount());
        // Consume only the smelting slot (fuel stays in 11).
        LogicalItemStack input = blockMenu.get(SMELT_SLOT);
        if (input.isEmpty()) {
            return 1;
        }
        if (!MenuProcessing.canFitOutput(blockMenu, recipe.get().result(), amount)) {
            return 1;
        }
        int left = input.count() - 1;
        blockMenu.set(SMELT_SLOT, left <= 0 ? LogicalItemStack.EMPTY : input.withCount(left));
        if (MenuProcessing.insertOutput(
                        blockMenu, LogicalItemStack.ofSlimefun(recipe.get().result(), amount))
                == 0) {
            crafted++;
        }
        return 1;
    }

    private Optional<SlimefunRecipe> findSmeltRecipe(BlockMenu menu) {
        LogicalItemStack input = menu.get(SMELT_SLOT);
        if (input.isEmpty()) {
            return Optional.empty();
        }
        return recipes.findShapeless(RecipeType.SMELTERY, List.of(input));
    }

    private boolean ignite(BlockMenu menu) {
        LogicalItemStack fuel = menu.get(FUEL_SLOT);
        if (fuel.isEmpty()) {
            return false;
        }
        int left = fuel.count() - 1;
        menu.set(FUEL_SLOT, left <= 0 ? LogicalItemStack.EMPTY : fuel.withCount(left));
        // Upstream: burnTime *= getFuelEfficiency() when efficiency > 0; efficiency ctor-1.
        int storedEfficiency = Math.max(0, fuelEfficiency - 1);
        int multiplier = storedEfficiency > 0 ? storedEfficiency : 1;
        burnDuration = BASE_FUEL_BURN * multiplier;
        burnRemaining = burnDuration;
        return true;
    }
}
