package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import io.github.imazere.slimefun.api.energy.EnergyNode;
import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.machine.MachineLocation;
import io.github.imazere.slimefun.api.recipe.RecipeIngredient;
import io.github.imazere.slimefun.api.tick.TickingMachine;

/**
 * Iron golem / wither assembler: consume a fixed ingredient list then spawn via {@link SpawnActor}.
 */
public final class EntityAssemblerLogic implements TickingMachine {
    @FunctionalInterface
    public interface SpawnActor {
        boolean spawn(MachineLocation origin, String entityId);
    }

    private final String name;
    private final EnergyNode energy;
    private final long energyPerTick;
    private final int ticksPerCycle;
    private final String entityId;
    private final List<RecipeIngredient> ingredients;
    private final Supplier<Optional<BlockMenu>> menu;
    private final Supplier<MachineLocation> location;
    private final SpawnActor actor;
    private int progress;
    private int spawned;

    public EntityAssemblerLogic(
            String name,
            EnergyNode energy,
            long energyPerTick,
            int ticksPerCycle,
            String entityId,
            List<RecipeIngredient> ingredients,
            Supplier<Optional<BlockMenu>> menu,
            Supplier<MachineLocation> location,
            SpawnActor actor) {
        this.name = Objects.requireNonNull(name, "name");
        this.energy = Objects.requireNonNull(energy, "energy");
        this.energyPerTick = energyPerTick;
        this.ticksPerCycle = Math.max(1, ticksPerCycle);
        this.entityId = Objects.requireNonNull(entityId, "entityId");
        this.ingredients = List.copyOf(Objects.requireNonNull(ingredients, "ingredients"));
        this.menu = Objects.requireNonNull(menu, "menu");
        this.location = Objects.requireNonNull(location, "location");
        this.actor = Objects.requireNonNull(actor, "actor");
    }

    public String name() {
        return name;
    }

    public int spawned() {
        return spawned;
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
        Optional<BlockMenu> live = menu.get();
        if (live.isEmpty()) {
            return 1;
        }
        BlockMenu blockMenu = live.get();
        if (!MenuProcessing.consumeIngredients(blockMenu, ingredients)) {
            return 1;
        }
        if (!actor.spawn(location.get(), entityId)) {
            // Refund is skipped — ingredients already consumed; world actor should rarely fail.
            return 1;
        }
        spawned++;
        return 1;
    }
}
