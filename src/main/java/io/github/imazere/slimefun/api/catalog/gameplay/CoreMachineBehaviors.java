package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.android.AndroidType;
import io.github.imazere.slimefun.api.android.AndroidWorldActor;
import io.github.imazere.slimefun.api.energy.EnergyNode;
import io.github.imazere.slimefun.api.energy.EnergyNodeType;
import io.github.imazere.slimefun.api.geo.GeoResource;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.machine.MachineDefinition;
import io.github.imazere.slimefun.api.machine.MachineLocation;
import io.github.imazere.slimefun.api.machine.PlacedMachineContext;
import io.github.imazere.slimefun.api.network.NetworkChannelType;
import io.github.imazere.slimefun.api.network.WirelessEndpoint;
import io.github.imazere.slimefun.api.recipe.RecipeType;
import io.github.imazere.slimefun.api.tick.TickingMachine;
import io.github.imazere.slimefun.api.world.StaticWorldEnvironmentView;
import io.github.imazere.slimefun.api.world.WorldEnvironmentView;

/**
 * Registers {@link MachineDefinition}s + prototype tickers for high-traffic core catalog machines.
 *
 * <p>Energy figures mirror upstream Spigot {@code SlimefunItemSetup}. Solar capacity-0 generators
 * use a small buffer so inserts are visible on NeoForge energy nodes. Enhanced furnaces, cargo
 * transfers, and electric smelting processors deepen inventory recipe / wireless behaviour where
 * the logical APIs allow.
 */
public final class CoreMachineBehaviors {
    private static final Map<SlimefunApi, CoreMachineBehaviors> REGISTERED_BY_API = new IdentityHashMap<>();

    private final List<Object> behaviors = new ArrayList<>();
    private final Map<String, ElectricConsumerLogic> consumers = new LinkedHashMap<>();
    private final Map<String, GeneratorLogic> generators = new LinkedHashMap<>();
    private final Map<String, IdleMachineLogic> idle = new LinkedHashMap<>();
    private final Map<String, EnhancedFurnaceLogic> furnaces = new LinkedHashMap<>();
    private final Map<SlimefunItemId, RecipeType> processingByMachine = new LinkedHashMap<>();
    private final Map<SlimefunItemId, ProcessingParams> processingParams = new LinkedHashMap<>();
    private final Map<SlimefunItemId, String> furnaceByMachine = new LinkedHashMap<>();
    private final List<SlimefunItemId> machineIds = new ArrayList<>();

    public List<Object> behaviors() {
        return Collections.unmodifiableList(behaviors);
    }

    public int consumerCount() {
        return consumers.size();
    }

    public int generatorCount() {
        return generators.size();
    }

    public int idleCount() {
        return idle.size();
    }

    public int furnaceCount() {
        return furnaces.size();
    }

    public List<SlimefunItemId> machineIds() {
        return Collections.unmodifiableList(machineIds);
    }

    public Map<SlimefunItemId, RecipeType> processingByMachine() {
        return Collections.unmodifiableMap(processingByMachine);
    }

    public Map<SlimefunItemId, ProcessingParams> processingParams() {
        return Collections.unmodifiableMap(processingParams);
    }

    public record ProcessingParams(long capacity, long energyPerTick, int ticksPerCycle) {}

    public Map<SlimefunItemId, String> furnaceByMachine() {
        return Collections.unmodifiableMap(furnaceByMachine);
    }

    public ElectricConsumerLogic consumer(String name) {
        return consumers.get(name);
    }

    public GeneratorLogic generator(String name) {
        return generators.get(name);
    }

    public EnhancedFurnaceLogic furnace(String name) {
        return furnaces.get(name);
    }

    public static CoreMachineBehaviors register(SlimefunApi api) {
        Objects.requireNonNull(api, "api");
        synchronized (REGISTERED_BY_API) {
            CoreMachineBehaviors existing = REGISTERED_BY_API.get(api);
            if (existing != null) {
                return existing;
            }
        }
        CoreMachineBehaviors pack = new CoreMachineBehaviors();

        pack.addFuelGenerator(
                api,
                id("coal_generator"),
                64L,
                8L,
                16,
                java.util.Set.of("minecraft:coal", "minecraft:charcoal", "minecraft:coal_block"));
        pack.addFuelGenerator(
                api,
                id("coal_generator_2"),
                256L,
                15L,
                12,
                java.util.Set.of("minecraft:coal", "minecraft:charcoal", "minecraft:coal_block"));
        pack.addFuelGenerator(
                api,
                id("lava_generator"),
                512L,
                10L,
                20,
                java.util.Set.of("minecraft:lava_bucket", "minecraft:magma_block"));
        pack.addFuelGenerator(
                api,
                id("lava_generator_2"),
                1024L,
                20L,
                16,
                java.util.Set.of("minecraft:lava_bucket", "minecraft:magma_block"));
        pack.addFuelGenerator(
                api,
                id("bio_reactor"),
                128L,
                4L,
                12,
                java.util.Set.of(
                        "minecraft:wheat",
                        "minecraft:carrot",
                        "minecraft:potato",
                        "minecraft:beetroot",
                        "minecraft:sugar_cane",
                        "minecraft:kelp"));
        pack.addFuelGenerator(
                api,
                id("combustion_reactor"),
                256L,
                12L,
                10,
                java.util.Set.of(
                        "minecraft:coal",
                        "minecraft:charcoal",
                        "minecraft:blaze_powder",
                        "slimefun:bucket_of_oil"));
        pack.addFuelGenerator(
                api,
                id("magnesium_generator"),
                128L,
                18L,
                8,
                java.util.Set.of("slimefun:magnesium_dust", "slimefun:magnesium_ingot"));

        pack.addSolar(api, id("solar_generator"), 2L, 0L);
        pack.addSolar(api, id("solar_generator_2"), 8L, 0L);
        pack.addSolar(api, id("solar_generator_3"), 32L, 0L);
        pack.addSolar(api, id("solar_generator_4"), 128L, 64L);

        pack.addCapacitor(api, id("battery"), 128L);
        pack.addCapacitor(api, id("small_capacitor"), 128L);
        pack.addCapacitor(api, id("medium_capacitor"), 512L);
        pack.addCapacitor(api, id("big_capacitor"), 1024L);
        pack.addCapacitor(api, id("large_capacitor"), 8192L);
        pack.addCapacitor(api, id("carbonado_edged_capacitor"), 65536L);
        pack.addCapacitor(api, id("energized_capacitor"), 524288L);
        pack.addEnergyRegulator(api, id("energy_regulator"), 1L);
        pack.addCapacitor(api, id("energy_connector"), 1L);

        // Electric furnaces / smelteries / ingot factories: energy + SMELTERY recipe consume.
        pack.addProcessingConsumer(api, id("electric_furnace"), 64L, 2L, 10, RecipeType.SMELTERY);
        pack.addProcessingConsumer(api, id("electric_furnace_2"), 128L, 3L, 5, RecipeType.SMELTERY);
        pack.addProcessingConsumer(api, id("electric_furnace_3"), 128L, 5L, 3, RecipeType.SMELTERY);
        pack.addProcessingConsumer(api, id("electric_smeltery"), 512L, 10L, 10, RecipeType.SMELTERY);
        pack.addProcessingConsumer(api, id("electric_smeltery_2"), 1024L, 20L, 4, RecipeType.SMELTERY);
        pack.addProcessingConsumer(
                api, id("electric_ingot_factory"), 256L, 4L, 10, RecipeType.SMELTERY);
        pack.addProcessingConsumer(
                api, id("electric_ingot_factory_2"), 256L, 7L, 5, RecipeType.SMELTERY);
        pack.addProcessingConsumer(
                api, id("electric_ingot_factory_3"), 512L, 20L, 2, RecipeType.SMELTERY);

        pack.addProcessingConsumer(api, id("electric_ore_grinder"), 128L, 6L, 10, RecipeType.ORE_CRUSHER);
        pack.addProcessingConsumer(api, id("electric_ore_grinder_2"), 512L, 15L, 3, RecipeType.ORE_CRUSHER);
        pack.addProcessingConsumer(api, id("electric_ore_grinder_3"), 1024L, 45L, 1, RecipeType.ORE_CRUSHER);
        pack.addProcessingConsumer(api, id("electric_gold_pan"), 128L, 1L, 10, requireType(api, "slimefun:gold_pan"));
        pack.addProcessingConsumer(api, id("electric_gold_pan_2"), 128L, 2L, 4, requireType(api, "slimefun:gold_pan"));
        pack.addProcessingConsumer(api, id("electric_gold_pan_3"), 512L, 7L, 1, requireType(api, "slimefun:gold_pan"));
        pack.addProcessingConsumer(api, id("electric_dust_washer"), 128L, 3L, 10, requireType(api, "slimefun:ore_washer"));
        pack.addProcessingConsumer(api, id("electric_dust_washer_2"), 128L, 5L, 5, requireType(api, "slimefun:ore_washer"));
        pack.addProcessingConsumer(api, id("electric_dust_washer_3"), 512L, 15L, 1, requireType(api, "slimefun:ore_washer"));
        pack.addProcessingConsumer(api, id("electric_ingot_pulverizer"), 512L, 7L, 10, RecipeType.GRIND_STONE);
        pack.addAutoEnchanter(api, id("auto_enchanter"), 128L, 9L, 10);
        pack.addAutoEnchanter(api, id("auto_enchanter_2"), 1024L, 24L, 5);
        pack.addProcessingConsumer(api, id("auto_drier"), 128L, 5L, 10, RecipeType.MACHINE);
        pack.addProcessingConsumer(api, id("auto_brewer"), 128L, 6L, 10, RecipeType.MACHINE);

        pack.addChargingBench(api, id("charging_bench"), 128L, 10L);
        pack.addProcessingConsumer(api, id("electrified_crucible"), 1024L, 24L, 10, RecipeType.SMELTERY);
        pack.addProcessingConsumer(api, id("electrified_crucible_2"), 1024L, 40L, 5, RecipeType.SMELTERY);
        pack.addProcessingConsumer(api, id("electrified_crucible_3"), 1024L, 60L, 3, RecipeType.SMELTERY);
        pack.addProcessingConsumer(
                api, id("heated_pressure_chamber"), 128L, 5L, 10, requireType(api, "slimefun:heated_pressure_chamber"));
        pack.addProcessingConsumer(
                api, id("heated_pressure_chamber_2"), 256L, 22L, 2, requireType(api, "slimefun:heated_pressure_chamber"));
        pack.addProcessingConsumer(api, id("electric_press"), 256L, 8L, 10, requireType(api, "slimefun:compressor"));
        pack.addProcessingConsumer(api, id("electric_press_2"), 1024L, 20L, 4, requireType(api, "slimefun:compressor"));
        pack.addAutoDisenchanter(api, id("auto_disenchanter"), 128L, 9L, 10);
        pack.addAutoDisenchanter(api, id("auto_disenchanter_2"), 1024L, 24L, 4);
        pack.addProcessingConsumer(api, id("auto_anvil"), 128L, 12L, 10, RecipeType.MACHINE);
        pack.addProcessingConsumer(api, id("auto_anvil_2"), 256L, 16L, 10, RecipeType.MACHINE);
        pack.addProcessingConsumer(api, id("book_binder"), 256L, 16L, 10, RecipeType.MACHINE);
        pack.addOilPump(api, id("oil_pump"), 256L, 14L);
        pack.addGeoMiner(api, id("geo_miner"), 512L, 24L, 1);
        pack.addProcessingConsumer(api, id("refinery"), 256L, 16L, 10, requireType(api, "slimefun:refinery"));
        pack.addProcessingConsumer(
                api, id("food_fabricator"), 256L, 7L, 10, requireType(api, "slimefun:food_fabricator"));
        pack.addProcessingConsumer(
                api, id("food_fabricator_2"), 512L, 24L, 2, requireType(api, "slimefun:food_fabricator"));
        pack.addProcessingConsumer(
                api, id("food_composter"), 256L, 8L, 10, requireType(api, "slimefun:food_composter"));
        pack.addProcessingConsumer(
                api, id("food_composter_2"), 512L, 26L, 1, requireType(api, "slimefun:food_composter"));
        pack.addProcessingConsumer(api, id("freezer"), 256L, 9L, 10, requireType(api, "slimefun:freezer"));
        pack.addProcessingConsumer(api, id("freezer_2"), 256L, 15L, 5, requireType(api, "slimefun:freezer"));
        pack.addProcessingConsumer(api, id("freezer_3"), 256L, 21L, 4, requireType(api, "slimefun:freezer"));
        pack.addProcessingConsumer(api, id("carbon_press"), 256L, 10L, 10, requireType(api, "slimefun:compressor"));
        pack.addProcessingConsumer(api, id("carbon_press_2"), 512L, 25L, 4, requireType(api, "slimefun:compressor"));
        pack.addProcessingConsumer(api, id("carbon_press_3"), 512L, 90L, 1, requireType(api, "slimefun:compressor"));
        pack.addProduceCollector(api, id("produce_collector"), 256L, 16L, 10, 2);
        pack.addFluidPump(api, id("fluid_pump"), 512L, 32L, 10);
        pack.addGrowthAccelerator(api, id("auto_breeder"), 1024L, 60L, 10, 3, GrowthAcceleratorLogic.Mode.ANIMAL);
        pack.addGrowthAccelerator(api, id("animal_growth_accelerator"), 1024L, 14L, 10, 4, GrowthAcceleratorLogic.Mode.ANIMAL);
        pack.addGrowthAccelerator(api, id("tree_growth_accelerator"), 1024L, 24L, 10, 4, GrowthAcceleratorLogic.Mode.TREE);
        pack.addGrowthAccelerator(api, id("crop_growth_accelerator"), 1024L, 25L, 4, 3, GrowthAcceleratorLogic.Mode.CROP);
        pack.addGrowthAccelerator(api, id("crop_growth_accelerator_2"), 1024L, 30L, 3, 5, GrowthAcceleratorLogic.Mode.CROP);
        pack.addEntityAssembler(
                api,
                id("iron_golem_assembler"),
                4096L,
                2048L,
                10,
                "minecraft:iron_golem",
                java.util.List.of(
                        io.github.imazere.slimefun.api.recipe.RecipeIngredient.ofVanilla("minecraft:iron_block", 4),
                        io.github.imazere.slimefun.api.recipe.RecipeIngredient.ofVanilla("minecraft:carved_pumpkin")));
        pack.addEntityAssembler(
                api,
                id("wither_assembler"),
                4096L,
                4096L,
                10,
                "minecraft:wither",
                java.util.List.of(
                        io.github.imazere.slimefun.api.recipe.RecipeIngredient.ofVanilla("minecraft:soul_sand", 4),
                        io.github.imazere.slimefun.api.recipe.RecipeIngredient.ofVanilla("minecraft:wither_skeleton_skull", 3)));
        pack.addProcessingConsumer(api, id("vanilla_auto_crafter"), 256L, 16L, 10, RecipeType.ENHANCED_CRAFTING_TABLE);
        pack.addProcessingConsumer(api, id("enhanced_auto_crafter"), 256L, 16L, 10, RecipeType.ENHANCED_CRAFTING_TABLE);
        pack.addProcessingConsumer(api, id("armor_auto_crafter"), 256L, 32L, 10, RecipeType.ARMOR_FORGE);

        pack.addGpsTransmitter(api, id("gps_transmitter"), 16L, 1L);
        pack.addGpsTransmitter(api, id("gps_transmitter_2"), 64L, 3L);
        pack.addGpsTransmitter(api, id("gps_transmitter_3"), 256L, 11L);
        pack.addGpsTransmitter(api, id("gps_transmitter_4"), 1024L, 43L);

        pack.addReactor(
                api,
                id("nuclear_reactor"),
                16384L,
                250L,
                20,
                java.util.Set.of(
                        "slimefun:uranium",
                        "slimefun:neptunium",
                        "slimefun:plutonium",
                        "slimefun:boosted_uranium"),
                java.util.Set.of("slimefun:reactor_collant_cell", "slimefun:nether_ice_coolant_cell"),
                java.util.Map.of(
                        "slimefun:uranium", id("neptunium"),
                        "slimefun:neptunium", id("plutonium")));
        pack.addReactor(
                api,
                id("netherstar_reactor"),
                32768L,
                512L,
                16,
                java.util.Set.of("minecraft:nether_star"),
                java.util.Set.of("slimefun:reactor_collant_cell", "slimefun:nether_ice_coolant_cell"),
                java.util.Map.of());

        // Enhanced furnaces: logical smelting bridge (speed / fuel / fortune from ItemSetup).
        pack.addEnhancedFurnace(api, id("enhanced_furnace"), 1, 1, 1);
        pack.addEnhancedFurnace(api, id("enhanced_furnace_2"), 2, 1, 1);
        pack.addEnhancedFurnace(api, id("enhanced_furnace_3"), 2, 2, 1);
        pack.addEnhancedFurnace(api, id("enhanced_furnace_4"), 3, 2, 1);
        pack.addEnhancedFurnace(api, id("enhanced_furnace_5"), 3, 2, 2);
        pack.addEnhancedFurnace(api, id("enhanced_furnace_6"), 3, 3, 2);
        pack.addEnhancedFurnace(api, id("enhanced_furnace_7"), 4, 3, 2);
        pack.addEnhancedFurnace(api, id("enhanced_furnace_8"), 4, 4, 2);
        pack.addEnhancedFurnace(api, id("enhanced_furnace_9"), 5, 4, 2);
        pack.addEnhancedFurnace(api, id("enhanced_furnace_10"), 5, 5, 2);
        pack.addEnhancedFurnace(api, id("enhanced_furnace_11"), 5, 5, 3);
        pack.addEnhancedFurnace(api, id("reinforced_furnace"), 10, 10, 3);
        pack.addEnhancedFurnace(api, id("carbonado_edged_furnace"), 20, 10, 3);

        pack.addGpsControlPanel(api, id("gps_control_panel"), 128L, 2L);
        for (String path : List.of(
                "gps_geo_scanner",
                "gps_teleporter_pylon",
                "gps_teleportation_matrix",
                "gps_activation_device_personal",
                "gps_activation_device_shared",
                "ignition_chamber",
                "solar_panel")) {
            pack.addIdle(api, id(path));
        }
        // Upstream ExpCollector: 1024 buffer / 20 J/s; vacuum radius 4.
        pack.addExpCollector(api, id("xp_collector"), 1024L, 20L, 4);
        pack.addIndustrialMiner(api, id("industrial_miner"), 256L, 16L, 10, 2);
        pack.addIndustrialMiner(api, id("advanced_industrial_miner"), 512L, 32L, 4, 4);
        pack.addBlockPlacer(api, id("block_placer"), 128L, 8L, 10);
        pack.addHologram(api, id("hologram_projector"));

        // Programmable androids: script runtime (default START-TURN_LEFT-REPEAT).
        // Tier selects fuel source: 1=SOLID, 2=LIQUID, 3=NUCLEAR (upstream AndroidFuelSource).
        pack.addAndroid(api, id("programmable_android"), AndroidType.NONE, 1);
        pack.addAndroid(api, id("programmable_android_farmer"), AndroidType.FARMER, 1);
        pack.addAndroid(api, id("programmable_android_butcher"), AndroidType.FIGHTER, 1);
        pack.addAndroid(api, id("programmable_android_fisherman"), AndroidType.FISHERMAN, 1);
        pack.addAndroid(api, id("programmable_android_miner"), AndroidType.MINER, 1);
        pack.addAndroid(api, id("programmable_android_woodcutter"), AndroidType.WOODCUTTER, 1);
        pack.addAndroid(api, id("programmable_android_2"), AndroidType.NONE, 2);
        pack.addAndroid(api, id("programmable_android_2_butcher"), AndroidType.FIGHTER, 2);
        pack.addAndroid(api, id("programmable_android_2_farmer"), AndroidType.ADVANCED_FARMER, 2);
        pack.addAndroid(api, id("programmable_android_2_fisherman"), AndroidType.FISHERMAN, 2);
        pack.addAndroid(api, id("programmable_android_3"), AndroidType.NONE, 3);
        pack.addAndroid(api, id("programmable_android_3_butcher"), AndroidType.FIGHTER, 3);
        pack.addAndroid(api, id("programmable_android_3_fisherman"), AndroidType.FISHERMAN, 3);

        pack.addCargo(
                api,
                id("cargo_manager"),
                WirelessEndpoint.Role.BIDIRECTIONAL,
                CargoNetworkLogic.Mode.MANAGER,
                10_000L);
        pack.addCargo(
                api,
                id("cargo_node"),
                WirelessEndpoint.Role.BIDIRECTIONAL,
                CargoNetworkLogic.Mode.CONNECTOR,
                0L);
        pack.addCargo(
                api,
                id("cargo_node_input"),
                WirelessEndpoint.Role.INPUT,
                CargoNetworkLogic.Mode.INPUT,
                0L);
        pack.addCargo(
                api,
                id("cargo_node_output"),
                WirelessEndpoint.Role.OUTPUT,
                CargoNetworkLogic.Mode.OUTPUT,
                0L);
        pack.addCargo(
                api,
                id("cargo_node_output_advanced"),
                WirelessEndpoint.Role.OUTPUT,
                CargoNetworkLogic.Mode.OUTPUT,
                0L);
        pack.addCargo(
                api,
                id("reactor_access_port"),
                WirelessEndpoint.Role.BIDIRECTIONAL,
                CargoNetworkLogic.Mode.MANAGER,
                10_000L);
        pack.addCargo(
                api,
                id("trash_can_block"),
                WirelessEndpoint.Role.INPUT,
                CargoNetworkLogic.Mode.TRASH,
                0L);
        pack.addCargo(
                api,
                id("android_interface_items"),
                WirelessEndpoint.Role.BIDIRECTIONAL,
                CargoNetworkLogic.Mode.CONNECTOR,
                0L);
        pack.addCargo(
                api,
                id("android_interface_fuel"),
                WirelessEndpoint.Role.INPUT,
                CargoNetworkLogic.Mode.INPUT,
                0L);
        // Cargo-adjacent placeables previously idle — join the ITEM transfer graph.
        pack.addCargo(
                api,
                id("output_chest"),
                WirelessEndpoint.Role.OUTPUT,
                CargoNetworkLogic.Mode.OUTPUT,
                0L);
        pack.addCargo(
                api,
                id("infused_hopper"),
                WirelessEndpoint.Role.INPUT,
                CargoNetworkLogic.Mode.INPUT,
                0L);

        synchronized (REGISTERED_BY_API) {
            REGISTERED_BY_API.put(api, pack);
        }
        return pack;
    }

    /** Test-only reset when multiple isolated {@link SlimefunApi} graphs are created in one JVM. */
    static void clearRegistrationCacheForTests() {
        synchronized (REGISTERED_BY_API) {
            REGISTERED_BY_API.clear();
        }
    }



    private void addAutoDisenchanter(
            SlimefunApi api, SlimefunItemId id, long capacity, long perTick, int ticksPerCycle) {
        addAutoEnchanter(api, id, capacity, perTick, ticksPerCycle, AutoEnchanterLogic::disenchantTransfer);
    }

    private void addGpsControlPanel(SlimefunApi api, SlimefunItemId id, long capacity, long perTick) {
        String key = id.path();
        EnergyNode node = EnergyNode.create(EnergyNodeType.CONSUMER, capacity);
        api.energy().addNode(node);
        ElectricConsumerLogic prototype = new ElectricConsumerLogic(key, node, perTick, 20);
        api.ticker().register(prototype);
        consumers.put(key, prototype);
        behaviors.add(prototype);
        machineIds.add(id);
        final long ept = perTick;
        api.machineDefinitions()
                .register(MachineDefinition.builder(id)
                        .energy(EnergyNodeType.CONSUMER, capacity)
                        .logic(ctx -> new GpsControlPanelLogic(
                                key, requireEnergy(ctx), ept, () -> api.menus().get(ctx.location())))
                        .build());
    }

    private void addAutoEnchanter(
            SlimefunApi api, SlimefunItemId id, long capacity, long perTick, int ticksPerCycle) {
        addAutoEnchanter(api, id, capacity, perTick, ticksPerCycle, WorldActionHooks.enchantTransfer());
    }

    private void addAutoEnchanter(
            SlimefunApi api,
            SlimefunItemId id,
            long capacity,
            long perTick,
            int ticksPerCycle,
            AutoEnchanterLogic.EnchantTransfer transfer) {
        String key = id.path();
        EnergyNode node = EnergyNode.create(EnergyNodeType.CONSUMER, capacity);
        api.energy().addNode(node);
        ElectricConsumerLogic prototype = new ElectricConsumerLogic(key, node, perTick, ticksPerCycle);
        api.ticker().register(prototype);
        consumers.put(key, prototype);
        behaviors.add(prototype);
        machineIds.add(id);
        final long ept = perTick;
        final int tpc = ticksPerCycle;
        api.machineDefinitions()
                .register(MachineDefinition.builder(id)
                        .energy(EnergyNodeType.CONSUMER, capacity)
                        .logic(ctx -> new AutoEnchanterLogic(
                                key,
                                requireEnergy(ctx),
                                ept,
                                tpc,
                                () -> api.menus().get(ctx.location()),
                                transfer))
                        .build());
    }

    private void addGrowthAccelerator(
            SlimefunApi api,
            SlimefunItemId id,
            long capacity,
            long perTick,
            int ticksPerCycle,
            int radius,
            GrowthAcceleratorLogic.Mode mode) {
        String key = id.path();
        EnergyNode node = EnergyNode.create(EnergyNodeType.CONSUMER, capacity);
        api.energy().addNode(node);
        ElectricConsumerLogic prototype = new ElectricConsumerLogic(key, node, perTick, ticksPerCycle);
        api.ticker().register(prototype);
        consumers.put(key, prototype);
        behaviors.add(prototype);
        machineIds.add(id);
        final long ept = perTick;
        final int tpc = ticksPerCycle;
        final int rad = radius;
        final GrowthAcceleratorLogic.Mode growthMode = mode;
        api.machineDefinitions()
                .register(MachineDefinition.builder(id)
                        .energy(EnergyNodeType.CONSUMER, capacity)
                        .logic(ctx -> new GrowthAcceleratorLogic(
                                key,
                                requireEnergy(ctx),
                                ept,
                                tpc,
                                rad,
                                growthMode,
                                () -> api.menus().get(ctx.location()),
                                ctx::location,
                                WorldActionHooks.growth()))
                        .build());
    }

    private void addEntityAssembler(
            SlimefunApi api,
            SlimefunItemId id,
            long capacity,
            long perTick,
            int ticksPerCycle,
            String entityId,
            java.util.List<io.github.imazere.slimefun.api.recipe.RecipeIngredient> ingredients) {
        String key = id.path();
        EnergyNode node = EnergyNode.create(EnergyNodeType.CONSUMER, capacity);
        api.energy().addNode(node);
        ElectricConsumerLogic prototype = new ElectricConsumerLogic(key, node, perTick, ticksPerCycle);
        api.ticker().register(prototype);
        consumers.put(key, prototype);
        behaviors.add(prototype);
        machineIds.add(id);
        final long ept = perTick;
        final int tpc = ticksPerCycle;
        final String entity = entityId;
        final java.util.List<io.github.imazere.slimefun.api.recipe.RecipeIngredient> ings = ingredients;
        api.machineDefinitions()
                .register(MachineDefinition.builder(id)
                        .energy(EnergyNodeType.CONSUMER, capacity)
                        .logic(ctx -> new EntityAssemblerLogic(
                                key,
                                requireEnergy(ctx),
                                ept,
                                tpc,
                                entity,
                                ings,
                                () -> api.menus().get(ctx.location()),
                                ctx::location,
                                WorldActionHooks.entitySpawn()))
                        .build());
    }

    private void addFluidPump(
            SlimefunApi api, SlimefunItemId id, long capacity, long perTick, int ticksPerCycle) {
        String key = id.path();
        EnergyNode node = EnergyNode.create(EnergyNodeType.CONSUMER, capacity);
        api.energy().addNode(node);
        ElectricConsumerLogic prototype = new ElectricConsumerLogic(key, node, perTick, ticksPerCycle);
        api.ticker().register(prototype);
        consumers.put(key, prototype);
        behaviors.add(prototype);
        machineIds.add(id);
        final long ept = perTick;
        final int tpc = ticksPerCycle;
        api.machineDefinitions()
                .register(MachineDefinition.builder(id)
                        .energy(EnergyNodeType.CONSUMER, capacity)
                        .fluidTank(8000L)
                        .logic(ctx -> new FluidPumpLogic(
                                key,
                                requireEnergy(ctx),
                                ept,
                                tpc,
                                () -> api.menus().get(ctx.location()),
                                ctx::fluidTank,
                                ctx::location,
                                WorldActionHooks.fluidPump()))
                        .build());
    }

    private void addProduceCollector(
            SlimefunApi api,
            SlimefunItemId id,
            long capacity,
            long perTick,
            int ticksPerCycle,
            int radius) {
        String key = id.path();
        EnergyNode node = EnergyNode.create(EnergyNodeType.CONSUMER, capacity);
        api.energy().addNode(node);
        ElectricConsumerLogic prototype = new ElectricConsumerLogic(key, node, perTick, ticksPerCycle);
        api.ticker().register(prototype);
        consumers.put(key, prototype);
        behaviors.add(prototype);
        machineIds.add(id);
        final long ept = perTick;
        final int tpc = ticksPerCycle;
        final int rad = radius;
        api.machineDefinitions()
                .register(MachineDefinition.builder(id)
                        .energy(EnergyNodeType.CONSUMER, capacity)
                        .logic(ctx -> new ProduceCollectorLogic(
                                key,
                                requireEnergy(ctx),
                                ept,
                                tpc,
                                rad,
                                () -> api.menus().get(ctx.location()),
                                ctx::location,
                                WorldActionHooks.produceAnimals()))
                        .build());
    }

    private void addExpCollector(
            SlimefunApi api, SlimefunItemId id, long capacity, long perTick, int radius) {
        String key = id.path();
        EnergyNode node = EnergyNode.create(EnergyNodeType.CONSUMER, capacity);
        api.energy().addNode(node);
        ElectricConsumerLogic prototype = new ElectricConsumerLogic(key, node, perTick, 1);
        api.ticker().register(prototype);
        consumers.put(key, prototype);
        behaviors.add(prototype);
        machineIds.add(id);
        final long ept = perTick;
        final int rad = radius;
        api.machineDefinitions()
                .register(MachineDefinition.builder(id)
                        .energy(EnergyNodeType.CONSUMER, capacity)
                        .logic(ctx -> new ExpCollectorLogic(
                                key,
                                requireEnergy(ctx),
                                ept,
                                rad,
                                () -> api.menus().get(ctx.location()),
                                ctx::location,
                                WorldActionHooks.expVacuum()))
                        .build());
    }

    private void addGpsTransmitter(SlimefunApi api, SlimefunItemId id, long capacity, long perTick) {
        String key = id.path();
        EnergyNode node = EnergyNode.create(EnergyNodeType.CONSUMER, capacity);
        api.energy().addNode(node);
        ElectricConsumerLogic prototype = new ElectricConsumerLogic(key, node, perTick, 1);
        api.ticker().register(prototype);
        consumers.put(key, prototype);
        behaviors.add(prototype);
        machineIds.add(id);
        final long ept = perTick;
        final long contrib = io.github.imazere.slimefun.api.gps.GpsComplexityPool.contributionForTransmitter(key);
        api.machineDefinitions()
                .register(MachineDefinition.builder(id)
                        .energy(EnergyNodeType.CONSUMER, capacity)
                        .logic(ctx -> new GpsTransmitterLogic(
                                key,
                                requireEnergy(ctx),
                                ept,
                                contrib,
                                api.gpsComplexity(),
                                () -> api.namedStorage()
                                        .loadMachineOwner(locationKey(ctx.location()))
                                        .map(java.util.UUID::fromString)))
                        .build());
    }


    private void addReactor(
            SlimefunApi api,
            SlimefunItemId id,
            long capacity,
            long perTick,
            int burnTicks,
            java.util.Set<String> fuels,
            java.util.Set<String> coolants,
            java.util.Map<String, SlimefunItemId> fuelByproducts) {
        String key = id.path();
        EnergyNode node = EnergyNode.create(EnergyNodeType.GENERATOR, capacity);
        api.energy().addNode(node);
        GeneratorLogic prototype = new GeneratorLogic(key, node, perTick);
        api.ticker().register(prototype);
        generators.put(key, prototype);
        behaviors.add(prototype);
        machineIds.add(id);
        final long ept = perTick;
        final int burn = burnTicks;
        final java.util.Set<String> fuelKeys = java.util.Set.copyOf(fuels);
        final java.util.Set<String> coolantKeys = java.util.Set.copyOf(coolants);
        final java.util.Map<String, SlimefunItemId> byproducts = java.util.Map.copyOf(fuelByproducts);
        api.machineDefinitions()
                .register(MachineDefinition.builder(id)
                        .energy(EnergyNodeType.GENERATOR, capacity)
                        .logic(ctx -> new ReactorLogic(
                                key,
                                requireEnergy(ctx),
                                ept,
                                burn,
                                fuelKeys,
                                coolantKeys,
                                byproducts,
                                () -> api.menus().get(ctx.location())))
                        .build());
    }

    private void addFuelGenerator(
            SlimefunApi api,
            SlimefunItemId id,
            long capacity,
            long perTick,
            int burnTicksPerFuel,
            java.util.Set<String> fuels) {
        String key = id.path();
        EnergyNode node = EnergyNode.create(EnergyNodeType.GENERATOR, capacity);
        api.energy().addNode(node);
        GeneratorLogic prototype = new GeneratorLogic(key, node, perTick);
        api.ticker().register(prototype);
        generators.put(key, prototype);
        behaviors.add(prototype);
        machineIds.add(id);

        final long ept = perTick;
        final int burn = burnTicksPerFuel;
        final java.util.Set<String> accepted = java.util.Set.copyOf(fuels);
        api.machineDefinitions()
                .register(MachineDefinition.builder(id)
                        .energy(EnergyNodeType.GENERATOR, capacity)
                        .logic(ctx -> new FuelGeneratorLogic(
                                key,
                                requireEnergy(ctx),
                                ept,
                                burn,
                                accepted,
                                () -> api.menus().get(ctx.location())))
                        .build());
    }

    private void addIndustrialMiner(
            SlimefunApi api,
            SlimefunItemId id,
            long capacity,
            long perTick,
            int ticksPerCycle,
            int radius) {
        String key = id.path();
        EnergyNode node = EnergyNode.create(EnergyNodeType.CONSUMER, capacity);
        api.energy().addNode(node);
        MachineLocation prototypeLoc = MachineLocation.of("minecraft:overworld", 0, 64, 0);
        IndustrialMinerLogic prototype = new IndustrialMinerLogic(
                key,
                node,
                perTick,
                ticksPerCycle,
                radius,
                Optional::empty,
                () -> prototypeLoc,
                AndroidWorldActor.noop(),
                () -> LogicalItemStack.ofVanilla("minecraft:cobblestone", 1));
        api.ticker().register(prototype);
        consumers.put(key, new ElectricConsumerLogic(key, node, perTick, ticksPerCycle));
        behaviors.add(prototype);
        machineIds.add(id);

        final long ept = perTick;
        final int tpc = ticksPerCycle;
        final int rad = radius;
        api.machineDefinitions()
                .register(MachineDefinition.builder(id)
                        .energy(EnergyNodeType.CONSUMER, capacity)
                        .logic(ctx -> new IndustrialMinerLogic(
                                key,
                                requireEnergy(ctx),
                                ept,
                                tpc,
                                rad,
                                () -> api.menus().get(ctx.location()),
                                ctx::location,
                                resolveMinerActor(ctx),
                                () -> LogicalItemStack.ofVanilla("minecraft:cobblestone", 1)))
                        .build());
    }

    private static AndroidWorldActor resolveMinerActor(PlacedMachineContext ctx) {
        return WorldActionHooks.industrialMiner(ctx);
    }

    private void addBlockPlacer(
            SlimefunApi api, SlimefunItemId id, long capacity, long perTick, int ticksPerCycle) {
        String key = id.path();
        EnergyNode node = EnergyNode.create(EnergyNodeType.CONSUMER, capacity);
        api.energy().addNode(node);
        MachineLocation prototypeLoc = MachineLocation.of("minecraft:overworld", 0, 64, 0);
        BlockPlacerLogic prototype = new BlockPlacerLogic(
                key,
                node,
                perTick,
                ticksPerCycle,
                Optional::empty,
                () -> prototypeLoc,
                (origin, stack) -> false);
        api.ticker().register(prototype);
        consumers.put(key, new ElectricConsumerLogic(key, node, perTick, ticksPerCycle));
        behaviors.add(prototype);
        machineIds.add(id);

        final long ept = perTick;
        final int tpc = ticksPerCycle;
        api.machineDefinitions()
                .register(MachineDefinition.builder(id)
                        .energy(EnergyNodeType.CONSUMER, capacity)
                        .logic(ctx -> new BlockPlacerLogic(
                                key,
                                requireEnergy(ctx),
                                ept,
                                tpc,
                                () -> api.menus().get(ctx.location()),
                                ctx::location,
                                WorldActionHooks.blockPlacer()))
                        .build());
    }

    private static RecipeType requireType(SlimefunApi api, String typeId) {
        return api.recipes()
                .getType(typeId)
                .orElseGet(() -> {
                    String[] parts = typeId.split(":", 2);
                    RecipeType type = new RecipeType(parts[0], parts[1]);
                    try {
                        api.recipes().registerType(type);
                    } catch (IllegalStateException ignored) {
                        // already registered
                    }
                    return api.recipes().getType(typeId).orElse(type);
                });
    }

    private void addGenerator(SlimefunApi api, SlimefunItemId id, long capacity, long perTick) {
        String key = id.path();
        EnergyNode node = EnergyNode.create(EnergyNodeType.GENERATOR, capacity);
        api.energy().addNode(node);
        GeneratorLogic logic = new GeneratorLogic(key, node, perTick);
        api.ticker().register(logic);
        generators.put(key, logic);
        behaviors.add(logic);
        machineIds.add(id);

        final long ept = perTick;
        api.machineDefinitions()
                .register(MachineDefinition.builder(id)
                        .energy(EnergyNodeType.GENERATOR, capacity)
                        .logic(ctx -> new GeneratorLogic(key, requireEnergy(ctx), ept))
                        .build());
    }

    private void addSolar(SlimefunApi api, SlimefunItemId id, long day, long night) {
        String key = id.path();
        long capacity = Math.max(64L, Math.max(day, night) * 8L);
        EnergyNode node = EnergyNode.create(EnergyNodeType.GENERATOR, capacity);
        api.energy().addNode(node);
        GeneratorLogic prototype = new GeneratorLogic(key, node, day);
        api.ticker().register(prototype);
        generators.put(key, prototype);
        behaviors.add(prototype);
        machineIds.add(id);

        final long dayRate = day;
        final long nightRate = night;
        api.machineDefinitions()
                .register(MachineDefinition.builder(id)
                        .energy(EnergyNodeType.GENERATOR, capacity)
                        .logic(ctx -> placeSolar(ctx, dayRate, nightRate))
                        .build());
    }

    private void addCapacitor(SlimefunApi api, SlimefunItemId id, long capacity) {
        String key = id.path();
        EnergyNode node = EnergyNode.create(EnergyNodeType.CAPACITOR, capacity);
        api.energy().addNode(node);
        IdleMachineLogic logic = new IdleMachineLogic(key);
        api.ticker().register(logic);
        idle.put(key, logic);
        behaviors.add(logic);
        machineIds.add(id);

        api.machineDefinitions()
                .register(MachineDefinition.builder(id)
                        .energy(EnergyNodeType.CAPACITOR, capacity)
                        .logic(ctx -> new IdleMachineLogic(key))
                        .build());
    }

    private void addEnergyRegulator(SlimefunApi api, SlimefunItemId id, long capacity) {
        String key = id.path();
        EnergyNode node = EnergyNode.create(EnergyNodeType.CAPACITOR, capacity);
        api.energy().addNode(node);
        EnergyRegulatorLogic logic = new EnergyRegulatorLogic(key, api.energy());
        api.ticker().register(logic);
        idle.put(key, new IdleMachineLogic(key));
        behaviors.add(logic);
        machineIds.add(id);

        api.machineDefinitions()
                .register(MachineDefinition.builder(id)
                        .energy(EnergyNodeType.CAPACITOR, capacity)
                        .logic(ctx -> new FePushRegulatorLogic(
                                key,
                                api.energy(),
                                EnergyRegulatorLogic.DEFAULT_MAX_PER_SOURCE,
                                ctx::location,
                                1024L))
                        .build());
    }

    private void addConsumer(
            SlimefunApi api, SlimefunItemId id, long capacity, long perTick, int ticksPerCycle) {
        String key = id.path();
        EnergyNode node = EnergyNode.create(EnergyNodeType.CONSUMER, capacity);
        api.energy().addNode(node);
        ElectricConsumerLogic logic = new ElectricConsumerLogic(key, node, perTick, ticksPerCycle);
        api.ticker().register(logic);
        consumers.put(key, logic);
        behaviors.add(logic);
        machineIds.add(id);

        final long ept = perTick;
        final int tpc = ticksPerCycle;
        api.machineDefinitions()
                .register(MachineDefinition.builder(id)
                        .energy(EnergyNodeType.CONSUMER, capacity)
                        .logic(ctx -> new ElectricConsumerLogic(key, requireEnergy(ctx), ept, tpc))
                        .build());
    }

    private void addProcessingConsumer(
            SlimefunApi api,
            SlimefunItemId id,
            long capacity,
            long perTick,
            int ticksPerCycle,
            RecipeType recipeType) {
        String key = id.path();
        EnergyNode node = EnergyNode.create(EnergyNodeType.CONSUMER, capacity);
        api.energy().addNode(node);
        // Prototype keeps ElectricConsumerLogic so existing energy assertions stay stable.
        ElectricConsumerLogic prototype =
                new ElectricConsumerLogic(key, node, perTick, ticksPerCycle);
        api.ticker().register(prototype);
        consumers.put(key, prototype);
        behaviors.add(prototype);
        machineIds.add(id);
        processingByMachine.put(id, recipeType);
        processingParams.put(id, new ProcessingParams(capacity, perTick, ticksPerCycle));

        final long ept = perTick;
        final int tpc = ticksPerCycle;
        final RecipeType type = recipeType;
        api.machineDefinitions()
                .register(MachineDefinition.builder(id)
                        .energy(EnergyNodeType.CONSUMER, capacity)
                        .logic(ctx -> new ProcessingConsumerLogic(
                                key,
                                requireEnergy(ctx),
                                ept,
                                tpc,
                                api.recipes(),
                                type,
                                () -> api.menus().get(ctx.location())))
                        .build());
    }

    private void addEnhancedFurnace(
            SlimefunApi api, SlimefunItemId id, int speed, int efficiency, int fortune) {
        String key = id.path();
        EnhancedFurnaceLogic logic = new EnhancedFurnaceLogic(
                key, speed, efficiency, fortune, api.recipes(), Optional::empty);
        api.ticker().register(logic);
        furnaces.put(key, logic);
        behaviors.add(logic);
        machineIds.add(id);
        furnaceByMachine.put(id, key);

        final int spd = speed;
        final int eff = efficiency;
        final int frt = fortune;
        api.machineDefinitions()
                .register(MachineDefinition.builder(id)
                        .logic(ctx -> new EnhancedFurnaceLogic(
                                key,
                                spd,
                                eff,
                                frt,
                                api.recipes(),
                                () -> api.menus().get(ctx.location())))
                        .build());
    }

    private void addIdle(SlimefunApi api, SlimefunItemId id) {
        String key = id.path();
        IdleMachineLogic logic = new IdleMachineLogic(key);
        api.ticker().register(logic);
        idle.put(key, logic);
        behaviors.add(logic);
        machineIds.add(id);

        api.machineDefinitions()
                .register(MachineDefinition.builder(id)
                        .logic(ctx -> new IdleMachineLogic(key))
                        .build());
    }

    private void addAndroid(SlimefunApi api, SlimefunItemId id, AndroidType type, int tier) {
        String key = id.path();
        AndroidScriptLogic logic = new AndroidScriptLogic(key, type, tier, Optional::empty);
        api.ticker().register(logic);
        behaviors.add(logic);
        machineIds.add(id);

        final AndroidType androidType = type;
        final int androidTier = tier;
        api.machineDefinitions()
                .register(MachineDefinition.builder(id)
                        .logic(ctx -> {
                            MachineLocation loc = ctx.location();
                            AndroidScriptLogic placed = new AndroidScriptLogic(
                                    key,
                                    androidType,
                                    androidTier,
                                    () -> api.menus().get(loc),
                                    AndroidWorldActor.noop(),
                                    loc.x().orElse(0),
                                    loc.y().orElse(64),
                                    loc.z().orElse(0));
                            api.namedStorage()
                                    .loadAndroidScript(locationKey(loc))
                                    .ifPresent(placed::setScript);
                            placed.setPaused(false);
                            return placed;
                        })
                        .build());
    }

    private void addChargingBench(SlimefunApi api, SlimefunItemId id, long capacity, long perTick) {
        String key = id.path();
        EnergyNode node = EnergyNode.create(EnergyNodeType.CONSUMER, capacity);
        api.energy().addNode(node);
        ChargingBenchLogic prototype =
                new ChargingBenchLogic(key, node, perTick, Optional::empty);
        api.ticker().register(prototype);
        consumers.put(key, new ElectricConsumerLogic(key, node, perTick, 10));
        behaviors.add(prototype);
        machineIds.add(id);

        final long ept = perTick;
        api.machineDefinitions()
                .register(MachineDefinition.builder(id)
                        .energy(EnergyNodeType.CONSUMER, capacity)
                        .logic(ctx -> new ChargingBenchLogic(
                                key, requireEnergy(ctx), ept, () -> api.menus().get(ctx.location())))
                        .build());
    }

    private void addOilPump(SlimefunApi api, SlimefunItemId id, long capacity, long perTick) {
        String key = id.path();
        EnergyNode node = EnergyNode.create(EnergyNodeType.CONSUMER, capacity);
        api.energy().addNode(node);
        MachineLocation prototypeLoc = MachineLocation.of("minecraft:overworld", 0, 64, 0);
        OilPumpLogic prototype = new OilPumpLogic(
                key, node, perTick, api.geoSupplies(), Optional::empty, () -> prototypeLoc);
        api.ticker().register(prototype);
        consumers.put(key, new ElectricConsumerLogic(key, node, perTick, 10));
        behaviors.add(prototype);
        machineIds.add(id);

        final long ept = perTick;
        api.machineDefinitions()
                .register(MachineDefinition.builder(id)
                        .energy(EnergyNodeType.CONSUMER, capacity)
                        .logic(ctx -> new OilPumpLogic(
                                key,
                                requireEnergy(ctx),
                                ept,
                                api.geoSupplies(),
                                () -> api.menus().get(ctx.location()),
                                ctx::location))
                        .build());
    }

    private void addHologram(SlimefunApi api, SlimefunItemId id) {
        String key = id.path();
        MachineLocation prototypeLoc = MachineLocation.of("minecraft:overworld", 0, 64, 0);
        HologramProjectorLogic logic =
                new HologramProjectorLogic(key, () -> prototypeLoc, api.namedStorage());
        api.ticker().register(logic);
        idle.put(key, new IdleMachineLogic(key));
        behaviors.add(logic);
        machineIds.add(id);

        api.machineDefinitions()
                .register(MachineDefinition.builder(id)
                        .logic(ctx -> new HologramProjectorLogic(
                                key, ctx::location, api.namedStorage()))
                        .build());
    }

    private static String locationKey(MachineLocation loc) {
        return loc.dimension().orElse("minecraft:overworld")
                + "@"
                + loc.x().orElse(0)
                + ","
                + loc.y().orElse(0)
                + ","
                + loc.z().orElse(0);
    }

    private void addGeoMiner(
            SlimefunApi api, SlimefunItemId id, long capacity, long perTick, int processingSpeed) {
        String key = id.path();
        EnergyNode node = EnergyNode.create(EnergyNodeType.CONSUMER, capacity);
        api.energy().addNode(node);
        MachineLocation prototypeLoc = MachineLocation.of("minecraft:overworld", 0, 64, 0);
        GeoMinerLogic prototype = new GeoMinerLogic(
                key,
                node,
                perTick,
                processingSpeed,
                api.geo(),
                api.geoSupplies(),
                Optional::empty,
                () -> prototypeLoc,
                () -> GeoResource.Dimension.OVERWORLD);
        api.ticker().register(prototype);
        consumers.put(key, new ElectricConsumerLogic(key, node, perTick, processingSpeed));
        behaviors.add(prototype);
        machineIds.add(id);

        final long ept = perTick;
        final int speed = processingSpeed;
        api.machineDefinitions()
                .register(MachineDefinition.builder(id)
                        .energy(EnergyNodeType.CONSUMER, capacity)
                        .logic(ctx -> new GeoMinerLogic(
                                key,
                                requireEnergy(ctx),
                                ept,
                                speed,
                                api.geo(),
                                api.geoSupplies(),
                                () -> api.menus().get(ctx.location()),
                                ctx::location,
                                () -> dimensionFrom(ctx.location())))
                        .build());
    }

    private static GeoResource.Dimension dimensionFrom(MachineLocation location) {
        String dim = location.dimension().orElse("minecraft:overworld");
        if (dim.contains("nether")) {
            return GeoResource.Dimension.NETHER;
        }
        if (dim.contains("end")) {
            return GeoResource.Dimension.END;
        }
        return GeoResource.Dimension.OVERWORLD;
    }

    private void addCargo(
            SlimefunApi api,
            SlimefunItemId id,
            WirelessEndpoint.Role role,
            CargoNetworkLogic.Mode mode,
            long storageCapacity) {
        String key = id.path();
        IdleMachineLogic prototype = new IdleMachineLogic(key);
        api.ticker().register(prototype);
        idle.put(key, prototype);
        behaviors.add(prototype);
        machineIds.add(id);

        final CargoNetworkLogic.Mode cargoMode = mode;
        MachineDefinition.Builder builder = MachineDefinition.builder(id)
                .wireless(NetworkChannelType.ITEM, role)
                .logic(ctx -> new CargoNetworkLogic(
                        key,
                        cargoMode,
                        api.worldMachines().wireless(),
                        ctx.requireWireless(),
                        ctx.storage().orElse(null),
                        () -> api.menus().get(ctx.location()),
                        loc -> api.menus().get(loc)));
        if (storageCapacity > 0L) {
            builder.storage(storageCapacity);
        }
        api.machineDefinitions().register(builder.build());
    }

    private static TickingMachine placeSolar(PlacedMachineContext ctx, long day, long night) {
        WorldEnvironmentView env = ctx.environment()
                .orElseGet(() -> new StaticWorldEnvironmentView("minecraft:overworld")
                        .setCell(
                                0,
                                64,
                                0,
                                StaticWorldEnvironmentView.Cell.EMPTY.withSeeSky(true).withLight(15)));
        MachineLocation loc = ctx.location();
        return new SolarGeneratorLogic(
                requireEnergy(ctx),
                env,
                loc.x().orElse(0),
                loc.y().orElse(64),
                loc.z().orElse(0),
                day,
                night);
    }

    private static EnergyNode requireEnergy(PlacedMachineContext ctx) {
        return ctx.energy()
                .orElseThrow(() -> new IllegalStateException("Machine placement missing energy node"));
    }

    private static SlimefunItemId id(String path) {
        return SlimefunItemId.parse("slimefun:" + path);
    }
}
