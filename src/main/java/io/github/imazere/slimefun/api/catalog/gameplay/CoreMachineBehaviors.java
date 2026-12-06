package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.energy.EnergyNode;
import io.github.imazere.slimefun.api.energy.EnergyNodeType;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.machine.MachineDefinition;
import io.github.imazere.slimefun.api.machine.MachineLocation;
import io.github.imazere.slimefun.api.machine.PlacedMachineContext;
import io.github.imazere.slimefun.api.network.NetworkChannelType;
import io.github.imazere.slimefun.api.network.WirelessEndpoint;
import io.github.imazere.slimefun.api.tick.TickingMachine;
import io.github.imazere.slimefun.api.world.StaticWorldEnvironmentView;
import io.github.imazere.slimefun.api.world.WorldEnvironmentView;

/**
 * Registers {@link MachineDefinition}s + prototype tickers for high-traffic core catalog machines.
 *
 * <p>Energy figures mirror upstream Spigot {@code SlimefunItemSetup}. Solar capacity-0 generators
 * use a small buffer so inserts are visible on NeoForge energy nodes.
 */
public final class CoreMachineBehaviors {
    private final List<Object> behaviors = new ArrayList<>();
    private final Map<String, ElectricConsumerLogic> consumers = new LinkedHashMap<>();
    private final Map<String, GeneratorLogic> generators = new LinkedHashMap<>();
    private final Map<String, IdleMachineLogic> idle = new LinkedHashMap<>();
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

    public List<SlimefunItemId> machineIds() {
        return Collections.unmodifiableList(machineIds);
    }

    public ElectricConsumerLogic consumer(String name) {
        return consumers.get(name);
    }

    public GeneratorLogic generator(String name) {
        return generators.get(name);
    }

    public static CoreMachineBehaviors register(SlimefunApi api) {
        CoreMachineBehaviors pack = new CoreMachineBehaviors();

        pack.addGenerator(api, id("coal_generator"), 64L, 8L);
        pack.addGenerator(api, id("coal_generator_2"), 256L, 15L);
        pack.addGenerator(api, id("lava_generator"), 512L, 10L);
        pack.addGenerator(api, id("lava_generator_2"), 1024L, 20L);
        pack.addGenerator(api, id("bio_reactor"), 128L, 4L);
        pack.addGenerator(api, id("combustion_reactor"), 256L, 12L);
        pack.addGenerator(api, id("magnesium_generator"), 128L, 18L);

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
        pack.addCapacitor(api, id("energy_regulator"), 1L);
        pack.addCapacitor(api, id("energy_connector"), 1L);

        pack.addConsumer(api, id("electric_furnace"), 64L, 2L, 10);
        pack.addConsumer(api, id("electric_furnace_2"), 128L, 3L, 5);
        pack.addConsumer(api, id("electric_furnace_3"), 128L, 5L, 3);
        pack.addConsumer(api, id("electric_ore_grinder"), 128L, 6L, 10);
        pack.addConsumer(api, id("electric_ore_grinder_2"), 512L, 15L, 3);
        pack.addConsumer(api, id("electric_ore_grinder_3"), 1024L, 45L, 1);
        pack.addConsumer(api, id("electric_smeltery"), 512L, 10L, 10);
        pack.addConsumer(api, id("electric_smeltery_2"), 1024L, 20L, 4);
        pack.addConsumer(api, id("electric_gold_pan"), 128L, 1L, 10);
        pack.addConsumer(api, id("electric_gold_pan_2"), 128L, 2L, 4);
        pack.addConsumer(api, id("electric_gold_pan_3"), 512L, 7L, 1);
        pack.addConsumer(api, id("electric_dust_washer"), 128L, 3L, 10);
        pack.addConsumer(api, id("electric_dust_washer_2"), 128L, 5L, 5);
        pack.addConsumer(api, id("electric_dust_washer_3"), 512L, 15L, 1);
        pack.addConsumer(api, id("electric_ingot_factory"), 256L, 4L, 10);
        pack.addConsumer(api, id("electric_ingot_factory_2"), 256L, 7L, 5);
        pack.addConsumer(api, id("electric_ingot_factory_3"), 512L, 20L, 2);
        pack.addConsumer(api, id("electric_ingot_pulverizer"), 512L, 7L, 10);
        pack.addConsumer(api, id("auto_enchanter"), 128L, 9L, 10);
        pack.addConsumer(api, id("auto_enchanter_2"), 1024L, 24L, 5);
        pack.addConsumer(api, id("auto_drier"), 128L, 5L, 10);
        pack.addConsumer(api, id("auto_brewer"), 128L, 6L, 10);

        // Remaining electric processors (upstream SlimefunItemSetup capacities / rates).
        pack.addConsumer(api, id("charging_bench"), 128L, 10L, 10);
        pack.addConsumer(api, id("electrified_crucible"), 1024L, 24L, 10);
        pack.addConsumer(api, id("electrified_crucible_2"), 1024L, 40L, 5);
        pack.addConsumer(api, id("electrified_crucible_3"), 1024L, 60L, 3);
        pack.addConsumer(api, id("heated_pressure_chamber"), 128L, 5L, 10);
        pack.addConsumer(api, id("heated_pressure_chamber_2"), 256L, 22L, 2);
        pack.addConsumer(api, id("electric_press"), 256L, 8L, 10);
        pack.addConsumer(api, id("electric_press_2"), 1024L, 20L, 4);
        pack.addConsumer(api, id("auto_disenchanter"), 128L, 9L, 10);
        pack.addConsumer(api, id("auto_disenchanter_2"), 1024L, 24L, 4);
        pack.addConsumer(api, id("auto_anvil"), 128L, 12L, 10);
        pack.addConsumer(api, id("auto_anvil_2"), 256L, 16L, 10);
        pack.addConsumer(api, id("book_binder"), 256L, 16L, 10);
        pack.addConsumer(api, id("oil_pump"), 256L, 14L, 10);
        pack.addConsumer(api, id("geo_miner"), 512L, 24L, 10);
        pack.addConsumer(api, id("refinery"), 256L, 16L, 10);
        pack.addConsumer(api, id("food_fabricator"), 256L, 7L, 10);
        pack.addConsumer(api, id("food_fabricator_2"), 512L, 24L, 2);
        pack.addConsumer(api, id("food_composter"), 256L, 8L, 10);
        pack.addConsumer(api, id("food_composter_2"), 512L, 26L, 1);
        pack.addConsumer(api, id("freezer"), 256L, 9L, 10);
        pack.addConsumer(api, id("freezer_2"), 256L, 15L, 5);
        pack.addConsumer(api, id("freezer_3"), 256L, 21L, 4);
        pack.addConsumer(api, id("carbon_press"), 256L, 10L, 10);
        pack.addConsumer(api, id("carbon_press_2"), 512L, 25L, 4);
        pack.addConsumer(api, id("carbon_press_3"), 512L, 90L, 1);
        pack.addConsumer(api, id("produce_collector"), 256L, 16L, 10);
        pack.addConsumer(api, id("fluid_pump"), 512L, 32L, 10);
        pack.addConsumer(api, id("auto_breeder"), 1024L, 60L, 10);
        pack.addConsumer(api, id("animal_growth_accelerator"), 1024L, 14L, 10);
        pack.addConsumer(api, id("tree_growth_accelerator"), 1024L, 24L, 10);
        pack.addConsumer(api, id("crop_growth_accelerator"), 1024L, 25L, 4);
        pack.addConsumer(api, id("crop_growth_accelerator_2"), 1024L, 30L, 3);
        pack.addConsumer(api, id("iron_golem_assembler"), 4096L, 2048L, 10);
        pack.addConsumer(api, id("wither_assembler"), 4096L, 4096L, 10);
        pack.addConsumer(api, id("vanilla_auto_crafter"), 256L, 16L, 10);
        pack.addConsumer(api, id("enhanced_auto_crafter"), 256L, 16L, 10);
        pack.addConsumer(api, id("armor_auto_crafter"), 256L, 32L, 10);

        // GPS transmitters: capacity = 4 << (2 * tier); consume each tick while active.
        pack.addConsumer(api, id("gps_transmitter"), 16L, 1L, 1);
        pack.addConsumer(api, id("gps_transmitter_2"), 64L, 3L, 1);
        pack.addConsumer(api, id("gps_transmitter_3"), 256L, 11L, 1);
        pack.addConsumer(api, id("gps_transmitter_4"), 1024L, 43L, 1);

        // Reactors as generators (upstream getEnergyProduction / getCapacity).
        pack.addGenerator(api, id("nuclear_reactor"), 16384L, 250L);
        pack.addGenerator(api, id("netherstar_reactor"), 32768L, 512L);

        for (String path : List.of(
                "enhanced_furnace",
                "enhanced_furnace_2",
                "enhanced_furnace_3",
                "enhanced_furnace_4",
                "enhanced_furnace_5",
                "enhanced_furnace_6",
                "enhanced_furnace_7",
                "enhanced_furnace_8",
                "enhanced_furnace_9",
                "enhanced_furnace_10",
                "enhanced_furnace_11",
                "reinforced_furnace",
                "carbonado_edged_furnace",
                "gps_control_panel",
                "gps_geo_scanner",
                "gps_teleporter_pylon",
                "gps_teleportation_matrix",
                "gps_activation_device_personal",
                "gps_activation_device_shared",
                "gps_emergency_transmitter",
                "ignition_chamber",
                "industrial_miner",
                "advanced_industrial_miner")) {
            pack.addIdle(api, id(path));
        }

        pack.addCargo(api, id("cargo_manager"), WirelessEndpoint.Role.BIDIRECTIONAL, 10_000L);
        pack.addCargo(api, id("cargo_node"), WirelessEndpoint.Role.BIDIRECTIONAL, 0L);
        pack.addCargo(api, id("cargo_node_input"), WirelessEndpoint.Role.INPUT, 0L);
        pack.addCargo(api, id("cargo_node_output"), WirelessEndpoint.Role.OUTPUT, 0L);
        pack.addCargo(api, id("cargo_node_output_advanced"), WirelessEndpoint.Role.OUTPUT, 0L);
        pack.addCargo(api, id("reactor_access_port"), WirelessEndpoint.Role.BIDIRECTIONAL, 10_000L);
        pack.addCargo(api, id("trash_can_block"), WirelessEndpoint.Role.INPUT, 0L);

        return pack;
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


    private void addCargo(
            SlimefunApi api, SlimefunItemId id, WirelessEndpoint.Role role, long storageCapacity) {
        String key = id.path();
        IdleMachineLogic logic = new IdleMachineLogic(key);
        api.ticker().register(logic);
        idle.put(key, logic);
        behaviors.add(logic);
        machineIds.add(id);

        MachineDefinition.Builder builder = MachineDefinition.builder(id)
                .wireless(NetworkChannelType.ITEM, role)
                .logic(ctx -> new IdleMachineLogic(key));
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
