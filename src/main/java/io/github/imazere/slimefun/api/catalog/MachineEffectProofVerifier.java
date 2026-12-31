package io.github.imazere.slimefun.api.catalog;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.android.AndroidType;
import io.github.imazere.slimefun.api.android.AndroidWorldActor;
import io.github.imazere.slimefun.api.catalog.gameplay.AndroidScriptLogic;
import io.github.imazere.slimefun.api.catalog.gameplay.AutoEnchanterLogic;
import io.github.imazere.slimefun.api.catalog.gameplay.BlockPlacerLogic;
import io.github.imazere.slimefun.api.catalog.gameplay.EnergyRegulatorLogic;
import io.github.imazere.slimefun.api.catalog.gameplay.ReactorLogic;
import io.github.imazere.slimefun.api.catalog.gameplay.CargoNetworkLogic;
import io.github.imazere.slimefun.api.catalog.gameplay.ChargingBenchLogic;
import io.github.imazere.slimefun.api.catalog.gameplay.CoreMachineBehaviors;
import io.github.imazere.slimefun.api.catalog.gameplay.CoreMachineMenus;
import io.github.imazere.slimefun.api.catalog.gameplay.CoreMultiblockBindings;
import io.github.imazere.slimefun.api.catalog.gameplay.EnhancedFurnaceLogic;
import io.github.imazere.slimefun.api.catalog.gameplay.FuelGeneratorLogic;
import io.github.imazere.slimefun.api.catalog.gameplay.GeoMinerLogic;
import io.github.imazere.slimefun.api.catalog.gameplay.GrowthAcceleratorLogic;
import io.github.imazere.slimefun.api.catalog.gameplay.IndustrialMinerLogic;
import io.github.imazere.slimefun.api.catalog.gameplay.MultiblockCraftLogic;
import io.github.imazere.slimefun.api.catalog.gameplay.OilPumpLogic;
import io.github.imazere.slimefun.api.catalog.gameplay.ProcessingConsumerLogic;
import io.github.imazere.slimefun.api.geo.ChunkGeoSupplies;
import io.github.imazere.slimefun.api.geo.GeoResource;
import io.github.imazere.slimefun.api.energy.EnergyNetwork;
import io.github.imazere.slimefun.api.energy.EnergyNode;
import io.github.imazere.slimefun.api.energy.EnergyNodeType;
import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.inventory.BlockMenuPreset;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.inventory.MenuSlotRole;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.machine.MachineLocation;
import io.github.imazere.slimefun.api.network.NetworkChannelType;
import io.github.imazere.slimefun.api.network.StorageNetwork;
import io.github.imazere.slimefun.api.network.WirelessEndpoint;
import io.github.imazere.slimefun.api.network.WirelessNetwork;
import io.github.imazere.slimefun.api.recipe.RecipeIngredient;
import io.github.imazere.slimefun.api.recipe.RecipeType;
import io.github.imazere.slimefun.api.recipe.SlimefunRecipe;

/**
 * Verifies logical machine / multiblock processors complete at least one craft cycle in the API
 * harness (same bar as {@code ProcessingConsumerLogicTest}).
 */
public final class MachineEffectProofVerifier {
    private static volatile Set<SlimefunItemId> cached;

    private MachineEffectProofVerifier() {}

    public static Set<SlimefunItemId> verified(SlimefunApi api) {
        Set<SlimefunItemId> hit = cached;
        if (hit != null) {
            return hit;
        }
        synchronized (MachineEffectProofVerifier.class) {
            if (cached != null) {
                return cached;
            }
            Set<SlimefunItemId> ids = new HashSet<>();
            CoreMachineMenus.register(api);
            CoreMachineBehaviors behaviors = CoreMachineBehaviors.register(api);
            for (var entry : behaviors.processingByMachine().entrySet()) {
                if (verifyProcessingConsumer(api, entry.getKey(), entry.getValue())) {
                    ids.add(entry.getKey());
                }
            }
            for (var entry : behaviors.furnaceByMachine().entrySet()) {
                if (verifyEnhancedFurnace(api, entry.getKey())) {
                    ids.add(entry.getKey());
                }
            }
            CoreMultiblockBindings multiblocks = CoreMultiblockBindings.register(api);
            for (var entry : multiblocks.recipeTypes().entrySet()) {
                if (verifyMultiblockCraft(api, entry.getValue())) {
                    ids.add(entry.getKey());
                }
            }
            verifyDedicatedMachines(api, ids);
            cached = Set.copyOf(ids);
            return cached;
        }
    }

    private static void verifyDedicatedMachines(SlimefunApi api, Set<SlimefunItemId> ids) {
        if (verifyOilPump(api)) {
            ids.add(SlimefunItemId.parse("slimefun:oil_pump"));
        }
        if (verifyGeoMiner(api)) {
            ids.add(SlimefunItemId.parse("slimefun:geo_miner"));
        }
        if (verifyChargingBench(api)) {
            ids.add(SlimefunItemId.parse("slimefun:charging_bench"));
        }
        if (verifyGrowthAccelerator("crop_growth_accelerator", GrowthAcceleratorLogic.Mode.CROP)) {
            ids.add(SlimefunItemId.parse("slimefun:crop_growth_accelerator"));
        }
        if (verifyGrowthAccelerator("tree_growth_accelerator", GrowthAcceleratorLogic.Mode.TREE)) {
            ids.add(SlimefunItemId.parse("slimefun:tree_growth_accelerator"));
        }
        if (verifyGrowthAccelerator("animal_growth_accelerator", GrowthAcceleratorLogic.Mode.ANIMAL)) {
            ids.add(SlimefunItemId.parse("slimefun:animal_growth_accelerator"));
        }
        if (verifyCoalGenerator()) {
            ids.add(SlimefunItemId.parse("slimefun:coal_generator"));
        }
        if (verifyLavaGenerator()) {
            ids.add(SlimefunItemId.parse("slimefun:lava_generator"));
        }
        if (verifyFuelGenerator(
                "bio_reactor", 24L, LogicalItemStack.ofSlimefun(SlimefunItemId.parse("slimefun:wheat_flour"), 8))) {
            ids.add(SlimefunItemId.parse("slimefun:bio_reactor"));
        }
        if (verifyFuelGenerator(
                "combustion_reactor",
                32L,
                LogicalItemStack.ofSlimefun(SlimefunItemId.parse("slimefun:carbon"), 4))) {
            ids.add(SlimefunItemId.parse("slimefun:combustion_reactor"));
        }
        for (var entry : ANDROID_TYPES.entrySet()) {
            if (verifyAndroid(entry.getKey(), entry.getValue())) {
                ids.add(SlimefunItemId.parse("slimefun:" + entry.getKey()));
            }
        }
        if (verifyCargoManager()) {
            ids.add(SlimefunItemId.parse("slimefun:cargo_manager"));
            ids.add(SlimefunItemId.parse("slimefun:cargo_node_input"));
            ids.add(SlimefunItemId.parse("slimefun:cargo_node_output"));
        }
        if (verifyIndustrialMiner()) {
            ids.add(SlimefunItemId.parse("slimefun:industrial_miner"));
            ids.add(SlimefunItemId.parse("slimefun:advanced_industrial_miner"));
        }
        if (verifyAutoEnchanter("auto_enchanter")) {
            ids.add(SlimefunItemId.parse("slimefun:auto_enchanter"));
        }
        if (verifyAutoEnchanter("auto_enchanter_2")) {
            ids.add(SlimefunItemId.parse("slimefun:auto_enchanter_2"));
        }
        if (verifyNuclearReactor()) {
            ids.add(SlimefunItemId.parse("slimefun:nuclear_reactor"));
        }
        if (verifyBlockPlacer()) {
            ids.add(SlimefunItemId.parse("slimefun:block_placer"));
        }
        if (verifyEnergyRegulatorItem()) {
            ids.add(SlimefunItemId.parse("slimefun:energy_regulator"));
        }
        if (verifyGrowthAccelerator("crop_growth_accelerator_2", GrowthAcceleratorLogic.Mode.CROP)) {
            ids.add(SlimefunItemId.parse("slimefun:crop_growth_accelerator_2"));
        }
    }

    private static boolean verifyAutoEnchanter(String path) {
        EnergyNode energy = EnergyNode.create(EnergyNodeType.CONSUMER, 128L);
        energy.insert(128L);
        BlockMenu menu = new BlockMenu(BlockMenuPreset.builder(SlimefunItemId.parse("slimefun:" + path))
                .title("enchanter")
                .rows(3)
                .inputSlots(10, 11)
                .outputSlots(14)
                .build());
        menu.set(10, LogicalItemStack.ofVanilla("minecraft:enchanted_book", 1));
        menu.set(11, LogicalItemStack.ofVanilla("minecraft:iron_sword", 1));
        AutoEnchanterLogic logic = new AutoEnchanterLogic(
                path, energy, path.contains("_2") ? 24L : 9L, 2, () -> Optional.of(menu), AutoEnchanterLogic::logicalTransfer);
        for (int i = 0; i < 3 && logic.applied() < 1; i++) {
            logic.tick();
        }
        return logic.applied() >= 1;
    }

    private static boolean verifyNuclearReactor() {
        EnergyNode energy = EnergyNode.create(EnergyNodeType.GENERATOR, 512L);
        BlockMenu menu = new BlockMenu(BlockMenuPreset.builder(SlimefunItemId.parse("slimefun:nuclear_reactor"))
                .title("reactor")
                .rows(3)
                .inputSlots(10, 11)
                .outputSlots(14)
                .build());
        menu.set(10, LogicalItemStack.ofSlimefun(SlimefunItemId.parse("slimefun:uranium"), 2));
        menu.set(11, LogicalItemStack.ofSlimefun(SlimefunItemId.parse("slimefun:reactor_collant_cell"), 2));
        ReactorLogic logic = new ReactorLogic(
                "nuclear_reactor",
                energy,
                16L,
                2,
                Set.of("slimefun:uranium"),
                Set.of("slimefun:reactor_collant_cell"),
                () -> Optional.of(menu));
        logic.tick();
        return logic.fuelsBurned() >= 1 && energy.stored() >= 16L;
    }

    private static boolean verifyBlockPlacer() {
        EnergyNode energy = EnergyNode.create(EnergyNodeType.CONSUMER, 128L);
        energy.insert(128L);
        BlockMenu menu = new BlockMenu(BlockMenuPreset.builder(SlimefunItemId.parse("slimefun:block_placer"))
                .title("placer")
                .rows(3)
                .inputSlots(10, 11)
                .outputSlots(14)
                .build());
        menu.set(10, LogicalItemStack.ofVanilla("minecraft:cobblestone", 3));
        MachineLocation loc = MachineLocation.of("minecraft:overworld", 1, 64, 1);
        java.util.concurrent.atomic.AtomicBoolean accept = new java.util.concurrent.atomic.AtomicBoolean(true);
        BlockPlacerLogic logic = new BlockPlacerLogic(
                "block_placer",
                energy,
                8L,
                2,
                () -> Optional.of(menu),
                () -> loc,
                (origin, stack) -> {
                    if (!accept.get()) {
                        return false;
                    }
                    return true;
                });
        for (int i = 0; i < 4 && logic.placed() < 1; i++) {
            logic.tick();
        }
        return logic.placed() >= 1;
    }

    private static boolean verifyEnergyRegulatorItem() {
        EnergyNetwork network = new EnergyNetwork();
        EnergyNode generator = EnergyNode.create(EnergyNodeType.GENERATOR, 500);
        EnergyNode consumer = EnergyNode.create(EnergyNodeType.CONSUMER, 200);
        network.addNode(generator);
        network.addNode(consumer);
        network.connect(generator.id(), consumer.id());
        generator.insert(100);
        EnergyRegulatorLogic regulator = new EnergyRegulatorLogic("energy_regulator", network, 40);
        return regulator.tick() > 0 && regulator.distributed() >= 40;
    }

    private static boolean verifyProcessingConsumer(
            SlimefunApi api, SlimefunItemId machineId, RecipeType recipeType) {
        Optional<SlimeRecipeProbe> probe = firstShapelessProbe(api, recipeType);
        if (probe.isEmpty()) {
            return false;
        }
        MachineLocation loc = MachineLocation.of("minecraft:overworld", 8, 64, 8);
        BlockMenu menu = api.menus().create(loc, machineId);
        menu.set(10, probe.get().input());
        EnergyNode energy = EnergyNode.create(EnergyNodeType.CONSUMER, 4096L);
        energy.insert(4096L);
        ProcessingConsumerLogic logic = new ProcessingConsumerLogic(
                machineId.path(),
                energy,
                32L,
                2,
                api.recipes(),
                recipeType,
                () -> Optional.of(menu));
        for (int i = 0; i < 32 && logic.crafted() < 1; i++) {
            logic.tick();
        }
        return logic.crafted() >= 1;
    }

    private static boolean verifyEnhancedFurnace(SlimefunApi api, SlimefunItemId furnaceId) {
        MachineLocation loc = MachineLocation.of("minecraft:overworld", 9, 64, 9);
        BlockMenu menu = api.menus().create(loc, furnaceId);
        menu.set(10, LogicalItemStack.ofSlimefun(SlimefunItemId.parse("slimefun:aluminum_dust"), 3));
        menu.set(11, LogicalItemStack.ofSlimefun(SlimefunItemId.parse("slimefun:carbon"), 2));
        EnhancedFurnaceLogic logic = new EnhancedFurnaceLogic(
                furnaceId.path(), 5, 5, 2, api.recipes(), () -> Optional.of(menu));
        for (int i = 0; i < 40 && logic.crafted() < 1; i++) {
            logic.tick();
        }
        return logic.crafted() >= 1;
    }

    private static boolean verifyMultiblockCraft(SlimefunApi api, RecipeType type) {
        for (SlimefunRecipe recipe : api.recipes().recipes()) {
            if (!recipe.type().equals(type)) {
                continue;
            }
            java.util.List<LogicalItemStack> offered = new java.util.ArrayList<>();
            for (RecipeIngredient ingredient : recipe.ingredients()) {
                if (!ingredient.isEmptySlot()) {
                    offered.add(ingredient.required());
                }
            }
            if (offered.isEmpty()) {
                continue;
            }
            if (offered.size() == 1) {
                SlimefunItemId held = offered.get(0).slimefunId().orElse(null);
                if (held != null
                        && MultiblockCraftLogic.craftFromHeld(
                                        api.recipes(), type, held, offered.get(0).count())
                                .isPresent()) {
                    return true;
                }
            }
            if (MultiblockCraftLogic.craftFromOffered(api.recipes(), type, offered).isPresent()) {
                return true;
            }
        }
        return false;
    }

    private static boolean verifyOilPump(SlimefunApi api) {
        SlimefunItemId pumpId = SlimefunItemId.parse("slimefun:oil_pump");
        MachineLocation loc = MachineLocation.of("minecraft:overworld", 32, 64, 32);
        BlockMenu menu = api.menus().create(loc, pumpId);
        menu.set(10, LogicalItemStack.ofVanilla("minecraft:bucket", 1));
        ChunkGeoSupplies.ChunkKey chunk = new ChunkGeoSupplies.ChunkKey("minecraft:overworld", 2, 2);
        api.geoSupplies()
                .markScanned(
                        chunk,
                        api.geo(),
                        GeoResource.Dimension.OVERWORLD,
                        Optional.of("minecraft:desert"));
        EnergyNode energy = EnergyNode.create(EnergyNodeType.CONSUMER, 1024L);
        energy.setStored(1024L);
        OilPumpLogic logic = new OilPumpLogic(
                "oil_pump", energy, 14L, api.geoSupplies(), () -> Optional.of(menu), () -> loc);
        for (int i = 0; i < OilPumpLogic.PROCESSING_TIME + 4 && logic.pumped() < 1; i++) {
            logic.tick();
        }
        return logic.pumped() >= 1;
    }

    private static boolean verifyGeoMiner(SlimefunApi api) {
        SlimefunItemId minerId = SlimefunItemId.parse("slimefun:geo_miner");
        MachineLocation loc = MachineLocation.of("minecraft:overworld", 16, 64, 16);
        BlockMenu menu = api.menus().create(loc, minerId);
        ChunkGeoSupplies.ChunkKey chunk = new ChunkGeoSupplies.ChunkKey("minecraft:overworld", 1, 1);
        api.geoSupplies().markScanned(chunk, api.geo(), GeoResource.Dimension.OVERWORLD);
        EnergyNode energy = EnergyNode.create(EnergyNodeType.CONSUMER, 512L);
        energy.setStored(512L);
        GeoMinerLogic logic = new GeoMinerLogic(
                "geo_miner",
                energy,
                24L,
                1,
                api.geo(),
                api.geoSupplies(),
                () -> Optional.of(menu),
                () -> loc,
                () -> GeoResource.Dimension.OVERWORLD);
        for (int i = 0; i < GeoMinerLogic.PROCESSING_TIME + 4 && logic.mined() < 1; i++) {
            logic.tick();
        }
        return logic.mined() >= 1;
    }

    private static boolean verifyChargingBench(SlimefunApi api) {
        MachineLocation loc = MachineLocation.of("minecraft:overworld", 0, 64, 0);
        BlockMenu menu = api.menus().create(loc, SlimefunItemId.parse("slimefun:charging_bench"));
        SlimefunItemId jetpack = SlimefunItemId.parse("slimefun:duralumin_jetpack");
        menu.set(10, LogicalItemStack.ofSlimefun(jetpack, 1).withCharge(0f));
        EnergyNode energy = EnergyNode.create(EnergyNodeType.CONSUMER, 128L);
        energy.setStored(128L);
        ChargingBenchLogic logic =
                new ChargingBenchLogic("charging_bench", energy, 10L, () -> Optional.of(menu));
        logic.tick();
        return logic.chargedTicks() >= 1;
    }

    private static boolean verifyGrowthAccelerator(String key, GrowthAcceleratorLogic.Mode mode) {
        EnergyNode energy = EnergyNode.create(EnergyNodeType.CONSUMER, 128L);
        energy.insert(128L);
        MachineLocation loc = MachineLocation.of("minecraft:overworld", 0, 64, 0);
        AtomicInteger calls = new AtomicInteger();
        GrowthAcceleratorLogic logic = new GrowthAcceleratorLogic(
                key,
                energy,
                10L,
                2,
                3,
                mode,
                Optional::empty,
                () -> loc,
                (origin, radius, m) -> {
                    calls.incrementAndGet();
                    return 1;
                });
        for (int i = 0; i < 2 && calls.get() < 1; i++) {
            logic.tick();
        }
        return calls.get() >= 1 && logic.accelerated() >= 1;
    }

    private static boolean verifyCoalGenerator() {
        return verifyFuelGenerator(
                "coal_generator", 8L, LogicalItemStack.ofVanilla("minecraft:coal", 2));
    }

    private static boolean verifyFuelGenerator(String path, long outputPerTick, LogicalItemStack fuelStack) {
        EnergyNode energy = EnergyNode.create(EnergyNodeType.GENERATOR, 64L);
        BlockMenu menu = new BlockMenu(BlockMenuPreset.builder(SlimefunItemId.parse("slimefun:" + path))
                .title(path)
                .rows(3)
                .inputSlots(10)
                .outputSlots(14)
                .build());
        menu.set(10, fuelStack);
        java.util.Set<String> fuels = new java.util.HashSet<>();
        fuelStack.slimefunId()
                .ifPresentOrElse(
                        id -> fuels.add(id.toString()),
                        () -> fuelStack.vanillaItemId().ifPresent(fuels::add));
        FuelGeneratorLogic logic = new FuelGeneratorLogic(
                path, energy, outputPerTick, 3, fuels, () -> Optional.of(menu));
        logic.tick();
        return logic.fuelsBurned() >= 1 && energy.stored() >= outputPerTick;
    }

    private static boolean verifyCargoManager() {
        WirelessNetwork wireless = new WirelessNetwork();
        MachineLocation inLoc = MachineLocation.of("minecraft:overworld", 0, 64, 0);
        MachineLocation outLoc = MachineLocation.of("minecraft:overworld", 2, 64, 0);
        MachineLocation mgrLoc = MachineLocation.of("minecraft:overworld", 1, 64, 0);
        wireless.addEndpoint(WirelessEndpoint.create(inLoc, NetworkChannelType.ITEM, WirelessEndpoint.Role.INPUT));
        wireless.addEndpoint(WirelessEndpoint.create(outLoc, NetworkChannelType.ITEM, WirelessEndpoint.Role.OUTPUT));
        WirelessEndpoint manager = WirelessEndpoint.create(
                mgrLoc, NetworkChannelType.ITEM, WirelessEndpoint.Role.BIDIRECTIONAL);
        wireless.addEndpoint(manager);
        BlockMenu inMenu = ioMenu(SlimefunItemId.parse("slimefun:cargo_node_input"));
        BlockMenu outMenu = ioMenu(SlimefunItemId.parse("slimefun:cargo_node_output"));
        BlockMenu mgrMenu = ioMenu(SlimefunItemId.parse("slimefun:cargo_manager"));
        SlimefunItemId item = SlimefunItemId.parse("slimefun:aluminum_ingot");
        inMenu.set(14, LogicalItemStack.ofSlimefun(item, 10));
        StorageNetwork storage = StorageNetwork.create(10_000L);
        CargoNetworkLogic logic = new CargoNetworkLogic(
                "cargo_manager",
                CargoNetworkLogic.Mode.MANAGER,
                wireless,
                manager,
                storage,
                () -> Optional.of(mgrMenu),
                loc -> {
                    if (loc.equals(inLoc)) {
                        return Optional.of(inMenu);
                    }
                    if (loc.equals(outLoc)) {
                        return Optional.of(outMenu);
                    }
                    if (loc.equals(mgrLoc)) {
                        return Optional.of(mgrMenu);
                    }
                    return Optional.empty();
                });
        for (int i = 0; i < 5 && logic.transfers() < 1; i++) {
            logic.tick();
        }
        return logic.transfers() >= 1;
    }

    private static BlockMenu ioMenu(SlimefunItemId id) {
        return new BlockMenu(BlockMenuPreset.builder(id)
                .title("io")
                .rows(3)
                .inputSlots(10, 11, 12)
                .outputSlots(14, 15, 16)
                .slot(13, MenuSlotRole.DECORATION)
                .build());
    }

    private static final java.util.Map<String, AndroidType> ANDROID_TYPES = java.util.Map.ofEntries(
            java.util.Map.entry("programmable_android", AndroidType.NONE),
            java.util.Map.entry("programmable_android_farmer", AndroidType.FARMER),
            java.util.Map.entry("programmable_android_butcher", AndroidType.FIGHTER),
            java.util.Map.entry("programmable_android_fisherman", AndroidType.FISHERMAN),
            java.util.Map.entry("programmable_android_miner", AndroidType.MINER),
            java.util.Map.entry("programmable_android_woodcutter", AndroidType.WOODCUTTER),
            java.util.Map.entry("programmable_android_2", AndroidType.NONE),
            java.util.Map.entry("programmable_android_2_butcher", AndroidType.FIGHTER),
            java.util.Map.entry("programmable_android_2_farmer", AndroidType.ADVANCED_FARMER),
            java.util.Map.entry("programmable_android_2_fisherman", AndroidType.FISHERMAN),
            java.util.Map.entry("programmable_android_3", AndroidType.NONE),
            java.util.Map.entry("programmable_android_3_butcher", AndroidType.FIGHTER),
            java.util.Map.entry("programmable_android_3_fisherman", AndroidType.FISHERMAN));

    private static boolean verifyLavaGenerator() {
        EnergyNode energy = EnergyNode.create(EnergyNodeType.GENERATOR, 64L);
        BlockMenu menu = new BlockMenu(BlockMenuPreset.builder(SlimefunItemId.parse("slimefun:lava_generator"))
                .title("lava")
                .rows(3)
                .inputSlots(10)
                .outputSlots(14)
                .build());
        menu.set(10, LogicalItemStack.ofVanilla("minecraft:lava_bucket", 1));
        FuelGeneratorLogic logic = new FuelGeneratorLogic(
                "lava_generator",
                energy,
                12L,
                3,
                Set.of("minecraft:lava_bucket"),
                () -> Optional.of(menu));
        logic.tick();
        return logic.fuelsBurned() >= 1 && energy.stored() >= 12;
    }

    private static boolean verifyAndroid(String path, AndroidType type) {
        SlimefunItemId id = SlimefunItemId.parse("slimefun:" + path);
        BlockMenu menu = new BlockMenu(BlockMenuPreset.builder(id)
                .title("Android")
                .rows(3)
                .slot(10, MenuSlotRole.INPUT)
                .build());
        menu.set(10, LogicalItemStack.ofVanilla("minecraft:coal", 2));
        AndroidScriptLogic logic = new AndroidScriptLogic(path, type, () -> Optional.of(menu));
        logic.setPaused(false);
        logic.setFuel(0);
        logic.tick();
        logic.tick();
        return logic.actions() >= 1;
    }

    private static boolean verifyIndustrialMiner() {
        EnergyNode energy = EnergyNode.create(EnergyNodeType.CONSUMER, 512L);
        energy.insert(512L);
        BlockMenu menu = new BlockMenu(BlockMenuPreset.builder(SlimefunItemId.parse("slimefun:industrial_miner"))
                .title("miner")
                .rows(3)
                .outputSlots(10, 11, 12)
                .slot(13, MenuSlotRole.DECORATION)
                .build());
        MachineLocation loc = MachineLocation.of("minecraft:overworld", 8, 64, 8);
        List<AndroidWorldActor.Pos> dug = new ArrayList<>();
        AndroidWorldActor actor = new AndroidWorldActor() {
            @Override
            public boolean dig(AndroidWorldActor.Pos pos) {
                dug.add(pos);
                return true;
            }

            @Override
            public boolean move(AndroidWorldActor.Pos from, AndroidWorldActor.Pos to) {
                return false;
            }

            @Override
            public boolean farm(AndroidWorldActor.Pos pos) {
                return false;
            }
        };
        IndustrialMinerLogic logic = new IndustrialMinerLogic(
                "industrial_miner",
                energy,
                16L,
                2,
                2,
                () -> Optional.of(menu),
                () -> loc,
                actor,
                () -> LogicalItemStack.ofVanilla("minecraft:cobblestone", 1));
        for (int i = 0; i < 32 && dug.isEmpty(); i++) {
            logic.tick();
        }
        return !dug.isEmpty();
    }

    private static Optional<SlimeRecipeProbe> firstShapelessProbe(SlimefunApi api, RecipeType type) {
        for (SlimefunRecipe recipe : api.recipes().recipes()) {
            if (!recipe.type().equals(type)) {
                continue;
            }
            for (RecipeIngredient ingredient : recipe.ingredients()) {
                if (ingredient.isEmptySlot()) {
                    continue;
                }
                Optional<SlimefunItemId> sf = ingredient.slimefunId();
                if (sf.isPresent()) {
                    return Optional.of(new SlimeRecipeProbe(
                            sf.get(), LogicalItemStack.ofSlimefun(sf.get(), Math.max(1, ingredient.count()))));
                }
            }
        }
        return Optional.empty();
    }

    private record SlimeRecipeProbe(SlimefunItemId inputId, LogicalItemStack input) {}
}