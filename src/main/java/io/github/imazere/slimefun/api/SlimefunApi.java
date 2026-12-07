package io.github.imazere.slimefun.api;

import java.util.Objects;

import io.github.imazere.slimefun.api.catalog.CoreFeatureSeeds;
import io.github.imazere.slimefun.api.catalog.IngredientCatalog;
import io.github.imazere.slimefun.api.catalog.gameplay.BackpackInventoryStore;
import io.github.imazere.slimefun.api.combat.CombatRegistry;
import io.github.imazere.slimefun.api.energy.EnergyNetwork;
import io.github.imazere.slimefun.api.event.AddonListenerRegistry;
import io.github.imazere.slimefun.api.fluid.FluidNetwork;
import io.github.imazere.slimefun.api.food.FoodRegistry;
import io.github.imazere.slimefun.api.geo.ChunkGeoSupplies;
import io.github.imazere.slimefun.api.geo.GeoResourceRegistry;
import io.github.imazere.slimefun.api.gps.GpsComplexityPool;
import io.github.imazere.slimefun.api.gps.GpsWaypointStore;
import io.github.imazere.slimefun.api.guide.GuideIndex;
import io.github.imazere.slimefun.api.i18n.LanguagePackRegistry;
import io.github.imazere.slimefun.api.inventory.BlockMenuRegistry;
import io.github.imazere.slimefun.api.item.ItemRegistry;
import io.github.imazere.slimefun.api.machine.MachineDefinitionRegistry;
import io.github.imazere.slimefun.api.machine.WorldMachineTracker;
import io.github.imazere.slimefun.api.multiblock.MultiblockRegistry;
import io.github.imazere.slimefun.api.network.StorageNetworkRegistry;
import io.github.imazere.slimefun.api.network.WirelessNetwork;
import io.github.imazere.slimefun.api.persistence.NamedWorldStorage;
import io.github.imazere.slimefun.api.persistence.WorldPersistenceHooks;
import io.github.imazere.slimefun.api.recipe.RecipeRegistry;
import io.github.imazere.slimefun.api.tick.MachineTickScheduler;
import io.github.imazere.slimefun.api.worldgen.WorldgenRegistry;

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
    private final NamedWorldStorage namedStorage;
    private final MachineDefinitionRegistry machineDefinitions;
    private final WorldMachineTracker worldMachines;
    private final BlockMenuRegistry menus;
    private final MultiblockRegistry multiblocks;
    private final AddonListenerRegistry listeners;
    private final GuideIndex guide;
    private final FluidNetwork fluids;
    private final CombatRegistry combat;
    private final FoodRegistry foods;
    private final WirelessNetwork wireless;
    private final StorageNetworkRegistry storage;
    private final WorldgenRegistry worldgen;
    private final IngredientCatalog catalog;
    private final GeoResourceRegistry geo;
    private final ChunkGeoSupplies geoSupplies;
    private final BackpackInventoryStore backpacks;
    private final LanguagePackRegistry languages;
    private final GpsWaypointStore gpsWaypoints = new GpsWaypointStore();
    private final GpsComplexityPool gpsComplexity = new GpsComplexityPool();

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
            GuideIndex guide,
            FluidNetwork fluids,
            CombatRegistry combat,
            FoodRegistry foods,
            WirelessNetwork wireless,
            StorageNetworkRegistry storage,
            WorldgenRegistry worldgen,
            IngredientCatalog catalog,
            GeoResourceRegistry geo,
            ChunkGeoSupplies geoSupplies,
            BackpackInventoryStore backpacks) {
        this(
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
                guide,
                fluids,
                combat,
                foods,
                wireless,
                storage,
                worldgen,
                catalog,
                geo,
                geoSupplies,
                backpacks,
                new LanguagePackRegistry());
    }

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
            GuideIndex guide,
            FluidNetwork fluids,
            CombatRegistry combat,
            FoodRegistry foods,
            WirelessNetwork wireless,
            StorageNetworkRegistry storage,
            WorldgenRegistry worldgen,
            IngredientCatalog catalog,
            GeoResourceRegistry geo,
            ChunkGeoSupplies geoSupplies,
            BackpackInventoryStore backpacks,
            LanguagePackRegistry languages) {
        this.items = Objects.requireNonNull(items, "items");
        this.recipes = Objects.requireNonNull(recipes, "recipes");
        this.ticker = Objects.requireNonNull(ticker, "ticker");
        this.energy = Objects.requireNonNull(energy, "energy");
        this.persistence = Objects.requireNonNull(persistence, "persistence");
        this.namedStorage = new NamedWorldStorage(persistence);
        this.machineDefinitions = Objects.requireNonNull(machineDefinitions, "machineDefinitions");
        this.worldMachines = Objects.requireNonNull(worldMachines, "worldMachines");
        this.menus = Objects.requireNonNull(menus, "menus");
        this.multiblocks = Objects.requireNonNull(multiblocks, "multiblocks");
        this.listeners = Objects.requireNonNull(listeners, "listeners");
        this.guide = Objects.requireNonNull(guide, "guide");
        this.fluids = Objects.requireNonNull(fluids, "fluids");
        this.combat = Objects.requireNonNull(combat, "combat");
        this.foods = Objects.requireNonNull(foods, "foods");
        this.wireless = Objects.requireNonNull(wireless, "wireless");
        this.storage = Objects.requireNonNull(storage, "storage");
        this.worldgen = Objects.requireNonNull(worldgen, "worldgen");
        this.catalog = Objects.requireNonNull(catalog, "catalog");
        this.geo = Objects.requireNonNull(geo, "geo");
        this.geoSupplies = Objects.requireNonNull(geoSupplies, "geoSupplies");
        this.backpacks = Objects.requireNonNull(backpacks, "backpacks");
        this.languages = Objects.requireNonNull(languages, "languages");
    }

    public static SlimefunApi createDefault() {
        ItemRegistry items = new ItemRegistry();
        RecipeRegistry recipes = new RecipeRegistry();
        MachineTickScheduler ticker = new MachineTickScheduler();
        EnergyNetwork energy = new EnergyNetwork();
        WorldPersistenceHooks persistence = new WorldPersistenceHooks();
        MachineDefinitionRegistry machineDefinitions = new MachineDefinitionRegistry();
        FluidNetwork fluids = new FluidNetwork();
        WirelessNetwork wireless = new WirelessNetwork();
        StorageNetworkRegistry storage = new StorageNetworkRegistry();
        WorldMachineTracker worldMachines =
                new WorldMachineTracker(energy, ticker, fluids, storage, wireless);
        BlockMenuRegistry menus = new BlockMenuRegistry();
        MultiblockRegistry multiblocks = new MultiblockRegistry();
        AddonListenerRegistry listeners = new AddonListenerRegistry();
        GuideIndex guide = GuideIndex.createDefault();
        CombatRegistry combat = new CombatRegistry();
        FoodRegistry foods = new FoodRegistry();
        WorldgenRegistry worldgen = new WorldgenRegistry();
        IngredientCatalog catalog = IngredientCatalog.createDefaultSeed();
        catalog.materialize(items);
        GeoResourceRegistry geo = GeoResourceRegistry.createDefault();
        ChunkGeoSupplies geoSupplies = new ChunkGeoSupplies();
        BackpackInventoryStore backpacks = new BackpackInventoryStore();
        backpacks.bindPersistence(persistence);
        SlimefunApi api = new SlimefunApi(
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
                guide,
                fluids,
                combat,
                foods,
                wireless,
                storage,
                worldgen,
                catalog,
                geo,
                geoSupplies,
                backpacks);
        CoreFeatureSeeds.apply(api);
        return api;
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

    /** Barrel / warp convenience over {@link #persistence()}. */
    public NamedWorldStorage namedStorage() {
        return namedStorage;
    }

    public GpsWaypointStore gpsWaypoints() {
        return gpsWaypoints;
    }

    public GpsComplexityPool gpsComplexity() {
        return gpsComplexity;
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

    public FluidNetwork fluids() {
        return fluids;
    }

    public CombatRegistry combat() {
        return combat;
    }

    public FoodRegistry foods() {
        return foods;
    }

    public WirelessNetwork wireless() {
        return wireless;
    }

    public StorageNetworkRegistry storage() {
        return storage;
    }

    public WorldgenRegistry worldgen() {
        return worldgen;
    }

    /** SF-core ingredient catalog hooks (full SlimefunItems seed roster + addon aliases). */
    public IngredientCatalog catalog() {
        return catalog;
    }

    /** GEO resource tables (salt / nether ice / uranium / oil). */
    public GeoResourceRegistry geo() {
        return geo;
    }

    /** Per-chunk GEO supplies after a scan. */
    public ChunkGeoSupplies geoSupplies() {
        return geoSupplies;
    }

    /** Portable backpack inventory store. */
    public BackpackInventoryStore backpacks() {
        return backpacks;
    }

    /** Resource-loadable Guide language packs ({@code assets/slimefun/lang/*.json}). */
    public LanguagePackRegistry languages() {
        return languages;
    }
}
