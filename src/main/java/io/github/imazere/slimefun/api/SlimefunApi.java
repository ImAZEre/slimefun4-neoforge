package io.github.imazere.slimefun.api;

import java.util.Objects;

import io.github.imazere.slimefun.api.energy.EnergyNetwork;
import io.github.imazere.slimefun.api.event.AddonListenerRegistry;
import io.github.imazere.slimefun.api.guide.GuideIndex;
import io.github.imazere.slimefun.api.inventory.BlockMenuRegistry;
import io.github.imazere.slimefun.api.item.ItemRegistry;
import io.github.imazere.slimefun.api.machine.MachineDefinitionRegistry;
import io.github.imazere.slimefun.api.machine.WorldMachineTracker;
import io.github.imazere.slimefun.api.multiblock.MultiblockRegistry;
import io.github.imazere.slimefun.api.persistence.WorldPersistenceHooks;
import io.github.imazere.slimefun.api.recipe.RecipeRegistry;
import io.github.imazere.slimefun.api.tick.MachineTickScheduler;

/**
 * Facade exposing core API services to addons.
 *
 * <p>Obtained from the loaded mod instance (see {@code Slimefun.getApi()}). Services are created
 * at mod construction and live for the process lifetime.
 */
public final class SlimefunApi {
    private final ItemRegistry items;
    private final RecipeRegistry recipes;
    private final MachineTickScheduler ticker;
    private final EnergyNetwork energy;
    private final WorldPersistenceHooks persistence;
    private final MachineDefinitionRegistry machineDefinitions;
    private final WorldMachineTracker worldMachines;
    private final BlockMenuRegistry menus;
    private final MultiblockRegistry multiblocks;
    private final AddonListenerRegistry listeners;
    private final GuideIndex guide;

    public SlimefunApi(
            ItemRegistry items,
            RecipeRegistry recipes,
            MachineTickScheduler ticker,
            EnergyNetwork energy,
            WorldPersistenceHooks persistence,
            MachineDefinitionRegistry machineDefinitions,
            WorldMachineTracker worldMachines,
            BlockMenuRegistry menus,
            MultiblockRegistry multiblocks,
            AddonListenerRegistry listeners,
            GuideIndex guide) {
        this.items = Objects.requireNonNull(items, "items");
        this.recipes = Objects.requireNonNull(recipes, "recipes");
        this.ticker = Objects.requireNonNull(ticker, "ticker");
        this.energy = Objects.requireNonNull(energy, "energy");
        this.persistence = Objects.requireNonNull(persistence, "persistence");
        this.machineDefinitions = Objects.requireNonNull(machineDefinitions, "machineDefinitions");
        this.worldMachines = Objects.requireNonNull(worldMachines, "worldMachines");
        this.menus = Objects.requireNonNull(menus, "menus");
        this.multiblocks = Objects.requireNonNull(multiblocks, "multiblocks");
        this.listeners = Objects.requireNonNull(listeners, "listeners");
        this.guide = Objects.requireNonNull(guide, "guide");
    }

    public static SlimefunApi createDefault() {
        ItemRegistry items = new ItemRegistry();
        RecipeRegistry recipes = new RecipeRegistry();
        MachineTickScheduler ticker = new MachineTickScheduler();
        EnergyNetwork energy = new EnergyNetwork();
        WorldPersistenceHooks persistence = new WorldPersistenceHooks();
        MachineDefinitionRegistry machineDefinitions = new MachineDefinitionRegistry();
        WorldMachineTracker worldMachines = new WorldMachineTracker(energy, ticker);
        BlockMenuRegistry menus = new BlockMenuRegistry();
        MultiblockRegistry multiblocks = new MultiblockRegistry();
        AddonListenerRegistry listeners = new AddonListenerRegistry();
        GuideIndex guide = GuideIndex.createDefault();
        return new SlimefunApi(
                items,
                recipes,
                ticker,
                energy,
                persistence,
                machineDefinitions,
                worldMachines,
                menus,
                multiblocks,
                listeners,
                guide);
    }

    public ItemRegistry items() {
        return items;
    }

    public RecipeRegistry recipes() {
        return recipes;
    }

    public MachineTickScheduler ticker() {
        return ticker;
    }

    public EnergyNetwork energy() {
        return energy;
    }

    public WorldPersistenceHooks persistence() {
        return persistence;
    }

    public MachineDefinitionRegistry machineDefinitions() {
        return machineDefinitions;
    }

    public WorldMachineTracker worldMachines() {
        return worldMachines;
    }

    public BlockMenuRegistry menus() {
        return menus;
    }

    public MultiblockRegistry multiblocks() {
        return multiblocks;
    }

    public AddonListenerRegistry listeners() {
        return listeners;
    }

    public GuideIndex guide() {
        return guide;
    }
}
