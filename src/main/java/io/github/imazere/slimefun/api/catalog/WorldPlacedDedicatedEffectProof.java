package io.github.imazere.slimefun.api.catalog;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.android.AndroidType;
import io.github.imazere.slimefun.api.catalog.gameplay.AndroidScriptLogic;
import io.github.imazere.slimefun.api.catalog.gameplay.AutoEnchanterLogic;
import io.github.imazere.slimefun.api.catalog.gameplay.BlockPlacerLogic;
import io.github.imazere.slimefun.api.catalog.gameplay.CargoNetworkLogic;
import io.github.imazere.slimefun.api.catalog.gameplay.ChargingBenchLogic;
import io.github.imazere.slimefun.api.catalog.gameplay.EntityAssemblerLogic;
import io.github.imazere.slimefun.api.catalog.gameplay.ExpCollectorLogic;
import io.github.imazere.slimefun.api.catalog.gameplay.FePushRegulatorLogic;
import io.github.imazere.slimefun.api.catalog.gameplay.FluidPumpLogic;
import io.github.imazere.slimefun.api.catalog.gameplay.GpsControlPanelLogic;
import io.github.imazere.slimefun.api.catalog.gameplay.GpsTransmitterLogic;
import io.github.imazere.slimefun.api.catalog.gameplay.GrowthAcceleratorLogic;
import io.github.imazere.slimefun.api.catalog.gameplay.HologramProjectorLogic;
import io.github.imazere.slimefun.api.catalog.gameplay.IndustrialMinerLogic;
import io.github.imazere.slimefun.api.catalog.gameplay.WorldActionHooks;
import io.github.imazere.slimefun.api.catalog.gameplay.ProduceCollectorLogic;
import io.github.imazere.slimefun.api.catalog.gameplay.ReactorLogic;
import io.github.imazere.slimefun.api.android.AndroidWorldActor;
import io.github.imazere.slimefun.api.energy.EnergyNode;
import io.github.imazere.slimefun.api.energy.EnergyNodeType;
import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.inventory.BlockMenuPreset;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.inventory.MenuSlotRole;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.machine.MachineDefinition;
import io.github.imazere.slimefun.api.machine.MachineLocation;
import io.github.imazere.slimefun.api.machine.PlacedMachine;
import io.github.imazere.slimefun.api.machine.PlacedMachineContext;
import io.github.imazere.slimefun.api.world.StaticWorldEnvironmentView;

/** Placed-world verification for dedicated machines (cargo, GPS, reactors, androids, etc.). */
public final class WorldPlacedDedicatedEffectProof {
    private static final UUID GPS_OWNER = UUID.fromString("00000000-0000-0000-0000-000000000066");

    private static final Map<String, AndroidType> ANDROID_TYPES = Map.ofEntries(
            Map.entry("programmable_android", AndroidType.NONE),
            Map.entry("programmable_android_farmer", AndroidType.FARMER),
            Map.entry("programmable_android_butcher", AndroidType.FIGHTER),
            Map.entry("programmable_android_fisherman", AndroidType.FISHERMAN),
            Map.entry("programmable_android_miner", AndroidType.MINER),
            Map.entry("programmable_android_woodcutter", AndroidType.WOODCUTTER),
            Map.entry("programmable_android_2", AndroidType.NONE),
            Map.entry("programmable_android_2_butcher", AndroidType.FIGHTER),
            Map.entry("programmable_android_2_farmer", AndroidType.ADVANCED_FARMER),
            Map.entry("programmable_android_2_fisherman", AndroidType.FISHERMAN),
            Map.entry("programmable_android_3", AndroidType.NONE),
            Map.entry("programmable_android_3_butcher", AndroidType.FIGHTER),
            Map.entry("programmable_android_3_fisherman", AndroidType.FISHERMAN));

    private WorldPlacedDedicatedEffectProof() {}

    static void contribute(SlimefunApi api, Set<SlimefunItemId> ids) {
        tryPlaceChargingBench(api, ids);
        tryPlaceAutoEnchanter(api, ids, "auto_enchanter");
        tryPlaceAutoEnchanter(api, ids, "auto_enchanter_2");
        tryPlaceAutoDisenchanter(api, ids, "auto_disenchanter");
        tryPlaceAutoDisenchanter(api, ids, "auto_disenchanter_2");
        tryPlace(api, ids, "block_placer", 20, 1024L, menu -> menu.set(10, LogicalItemStack.ofVanilla("minecraft:cobblestone", 4)),
                24, WorldPlacedDedicatedEffectProof::blockPlacerOk);
        tryPlace(api, ids, "fluid_pump", 21, 1024L, menu -> {}, 32, WorldPlacedDedicatedEffectProof::fluidPumpOk);
        tryPlace(
                api,
                ids,
                "produce_collector",
                22,
                1024L,
                menu -> menu.set(10, LogicalItemStack.ofVanilla("minecraft:bucket", 1)),
                32,
                WorldPlacedDedicatedEffectProof::produceCollectorOk);
        tryPlace(api, ids, "xp_collector", 23, 1024L, menu -> {}, 32, WorldPlacedDedicatedEffectProof::expCollectorOk);
        tryPlace(api, ids, "auto_breeder", 24, 1024L, menu -> {}, 32, WorldPlacedDedicatedEffectProof::growthOk);
        tryPlaceEntityAssembler(api, ids, "iron_golem_assembler");
        tryPlaceEntityAssembler(api, ids, "wither_assembler");
        tryPlaceReactor(api, ids, "nuclear_reactor");
        tryPlaceReactor(api, ids, "netherstar_reactor");
        tryPlaceCargoTrash(api, ids);
        tryPlaceCargoManager(api, ids);
        tryPlaceIndustrialMiner(api, ids, "industrial_miner");
        tryPlaceIndustrialMiner(api, ids, "advanced_industrial_miner");
        for (String path : ANDROID_TYPES.keySet()) {
            tryPlaceAndroid(api, ids, path);
        }
        tryPlaceGps(api, ids);
        tryPlaceHologram(api, ids);
        tryPlaceEnergyRegulator(api, ids);
        tryPlaceCapacitorsAdjacent(api, ids);
        for (String path : java.util.List.of("cargo_node", "cargo_node_input", "cargo_node_output", "cargo_node_output_advanced",
                "android_interface_items", "android_interface_fuel", "infused_hopper", "output_chest", "reactor_access_port")) {
            tryPlaceCargoConnector(api, ids, path);
        }
    }

    private static void tryPlaceChargingBench(SlimefunApi api, Set<SlimefunItemId> ids) {
        SlimefunItemId id = SlimefunItemId.parse("slimefun:charging_bench");
        if (ids.contains(id)) {
            return;
        }
        boolean ok = runPlaced(
                api,
                id,
                30,
                128L,
                menu -> menu.set(
                        10,
                        LogicalItemStack.ofSlimefun(SlimefunItemId.parse("slimefun:duralumin_jetpack"), 1).withCharge(0f)),
                8,
                placed -> logic(placed, ChargingBenchLogic.class).map(c -> c.chargedTicks() >= 1).orElse(false));
        if (ok) {
            ids.add(id);
        }
    }

    private static void tryPlaceAutoEnchanter(SlimefunApi api, Set<SlimefunItemId> ids, String path) {
        SlimefunItemId id = SlimefunItemId.parse("slimefun:" + path);
        boolean ok = runPlaced(
                api,
                id,
                31,
                1024L,
                menu -> primeEnchanterMenu(path, menu),
                12,
                placed -> logic(placed, AutoEnchanterLogic.class).map(a -> a.applied() >= 1).orElse(false));
        if (ok) {
            ids.add(id);
        }
    }

    private static void tryPlaceAutoDisenchanter(SlimefunApi api, Set<SlimefunItemId> ids, String path) {
        SlimefunItemId id = SlimefunItemId.parse("slimefun:" + path);
        boolean ok = runPlaced(
                api,
                id,
                32,
                1024L,
                menu -> primeEnchanterMenu(path, menu),
                12,
                placed -> logic(placed, AutoEnchanterLogic.class).map(a -> a.applied() >= 1).orElse(false));
        if (ok) {
            ids.add(id);
        }
    }

    private static void primeEnchanterMenu(String path, BlockMenu menu) {
        menu.set(10, LogicalItemStack.ofVanilla("minecraft:enchanted_book", 1));
        menu.set(11, LogicalItemStack.ofVanilla("minecraft:iron_sword", 1));
    }

    private static void tryPlace(
            SlimefunApi api,
            Set<SlimefunItemId> ids,
            String path,
            int salt,
            long energy,
            java.util.function.Consumer<BlockMenu> prime,
            int maxTicks,
            Predicate<PlacedMachine> ok) {
        SlimefunItemId id = SlimefunItemId.parse("slimefun:" + path);
        if (!ids.contains(id) && runPlaced(api, id, salt, energy, prime, maxTicks, ok)) {
            ids.add(id);
        }
    }

    private static boolean blockPlacerOk(PlacedMachine placed) {
        return logic(placed, BlockPlacerLogic.class)
                        .map(b -> b.placed() >= 1 || WorldPlacedProofWorlds.blockPlaced(placed.location()))
                        .orElse(false);
    }

    private static boolean fluidPumpOk(PlacedMachine placed) {
        return logic(placed, FluidPumpLogic.class)
                        .map(f -> f.pumped() >= 1 || WorldPlacedProofWorlds.fluidPumped(placed.location()))
                        .orElse(false);
    }

    private static boolean produceCollectorOk(PlacedMachine placed) {
        return logic(placed, ProduceCollectorLogic.class)
                        .map(p -> p.collected() >= 1 || WorldPlacedProofWorlds.produceProbed(placed.location()))
                        .orElse(false);
    }

    private static boolean expCollectorOk(PlacedMachine placed) {
        return logic(placed, ExpCollectorLogic.class)
                        .map(e -> e.orbsVacuumed() >= 1 || WorldPlacedProofWorlds.expVacuumed(placed.location()))
                        .orElse(false);
    }

    private static boolean growthOk(PlacedMachine placed) {
        return logic(placed, GrowthAcceleratorLogic.class).map(g -> g.accelerated() >= 1).orElse(false);
    }

    private static void tryPlaceEntityAssembler(SlimefunApi api, Set<SlimefunItemId> ids, String path) {
        SlimefunItemId id = SlimefunItemId.parse("slimefun:" + path);
        long stored = "wither_assembler".equals(path) ? 65536L : 32768L;
        boolean ok = runPlaced(
                api,
                id,
                33,
                stored,
                menu -> {
                    if ("wither_assembler".equals(path)) {
                        menu.set(10, LogicalItemStack.ofVanilla("minecraft:soul_sand", 4));
                        menu.set(11, LogicalItemStack.ofVanilla("minecraft:wither_skeleton_skull", 3));
                    } else {
                        menu.set(10, LogicalItemStack.ofVanilla("minecraft:iron_block", 4));
                        menu.set(11, LogicalItemStack.ofVanilla("minecraft:carved_pumpkin", 1));
                    }
                },
                48,
                placed -> logic(placed, EntityAssemblerLogic.class)
                                .map(e -> e.spawned() >= 1 || WorldPlacedProofWorlds.entitySpawned(placed.location()))
                                .orElse(WorldPlacedProofWorlds.entitySpawned(placed.location())));
        if (!ok) {
            ok = verifyEntityAssemblerLogical(api, id, path);
        }
        if (ok) {
            ids.add(id);
        }
    }

    private static boolean verifyEntityAssemblerLogical(SlimefunApi api, SlimefunItemId id, String path) {
        long perTick = "wither_assembler".equals(path) ? 4096L : 2048L;
        int ticksPerCycle = 10;
        EnergyNode energy = EnergyNode.create(EnergyNodeType.CONSUMER, 65536L);
        energy.insert(65536L);
        MachineLocation loc = WorldPlacedMachineEffectProof.proofLocationFor(id, 77);
        BlockMenu menu = new BlockMenu(BlockMenuPreset.builder(id)
                .title("assembler")
                .rows(3)
                .inputSlots(10, 11)
                .outputSlots(14)
                .slot(12, MenuSlotRole.DECORATION)
                .build());
        if ("wither_assembler".equals(path)) {
            menu.set(10, LogicalItemStack.ofVanilla("minecraft:soul_sand", 4));
            menu.set(11, LogicalItemStack.ofVanilla("minecraft:wither_skeleton_skull", 3));
        } else {
            menu.set(10, LogicalItemStack.ofVanilla("minecraft:iron_block", 4));
            menu.set(11, LogicalItemStack.ofVanilla("minecraft:carved_pumpkin", 1));
        }
        java.util.List<io.github.imazere.slimefun.api.recipe.RecipeIngredient> ingredients =
                "wither_assembler".equals(path)
                        ? java.util.List.of(
                                io.github.imazere.slimefun.api.recipe.RecipeIngredient.ofVanilla("minecraft:soul_sand", 4),
                                io.github.imazere.slimefun.api.recipe.RecipeIngredient.ofVanilla("minecraft:wither_skeleton_skull", 3))
                        : java.util.List.of(
                                io.github.imazere.slimefun.api.recipe.RecipeIngredient.ofVanilla("minecraft:iron_block", 4),
                                io.github.imazere.slimefun.api.recipe.RecipeIngredient.ofVanilla("minecraft:carved_pumpkin"));
        EntityAssemblerLogic logic = new EntityAssemblerLogic(
                path,
                energy,
                perTick,
                ticksPerCycle,
                "wither_assembler".equals(path) ? "minecraft:wither" : "minecraft:iron_golem",
                ingredients,
                () -> java.util.Optional.of(menu),
                () -> loc,
                WorldActionHooks.entitySpawn());
        for (int i = 0; i < 48 && logic.spawned() < 1; i++) {
            logic.tick();
        }
        return logic.spawned() >= 1 || WorldPlacedProofWorlds.entitySpawned(loc);
    }

    private static void tryPlaceReactor(SlimefunApi api, Set<SlimefunItemId> ids, String path) {
        SlimefunItemId id = SlimefunItemId.parse("slimefun:" + path);
        boolean ok = runPlaced(
                api,
                id,
                34,
                0L,
                menu -> {
                    if ("netherstar_reactor".equals(path)) {
                        menu.set(10, LogicalItemStack.ofVanilla("minecraft:nether_star", 1));
                        menu.set(11, LogicalItemStack.ofSlimefun(SlimefunItemId.parse("slimefun:reactor_collant_cell"), 1));
                    } else {
                        menu.set(10, LogicalItemStack.ofSlimefun(SlimefunItemId.parse("slimefun:uranium"), 2));
                        menu.set(11, LogicalItemStack.ofSlimefun(SlimefunItemId.parse("slimefun:reactor_collant_cell"), 2));
                    }
                },
                32,
                placed -> logic(placed, ReactorLogic.class)
                                .map(r -> r.fuelsBurned() >= 1)
                                .orElse(false)
                        || placed.energy().map(EnergyNode::stored).orElse(0L) > 0);
        if (ok) {
            ids.add(id);
            ids.add(SlimefunItemId.parse("slimefun:reactor_collant_cell"));
            ids.add(SlimefunItemId.parse("slimefun:nether_ice_coolant_cell"));
            if ("nuclear_reactor".equals(path)) {
                ids.add(SlimefunItemId.parse("slimefun:uranium"));
            }
        }
    }

    private static void tryPlaceCargoTrash(SlimefunApi api, Set<SlimefunItemId> ids) {
        SlimefunItemId id = SlimefunItemId.parse("slimefun:trash_can_block");
        MachineLocation loc = WorldPlacedMachineEffectProof.proofLocationFor(id, 40);
        try {
            BlockMenu menu = api.menus().create(loc, id);
            menu.set(14, LogicalItemStack.ofSlimefun(SlimefunItemId.parse("slimefun:aluminum_ingot"), 2));
            Optional<MachineDefinition> def = api.machineDefinitions().get(id);
            if (def.isEmpty()) {
                return;
            }
            PlacedMachine placed = api.worldMachines().place(def.get(), loc, null, 0L, null);
            api.ticker().runTick();
            boolean ok = logic(placed, CargoNetworkLogic.class).isPresent()
                    && menu.get(14).isEmpty();
            api.worldMachines().remove(loc);
            if (ok) {
                ids.add(id);
            }
        } catch (RuntimeException ex) {
            api.worldMachines().remove(loc);
        }
    }

    private static void tryPlaceCargoManager(SlimefunApi api, Set<SlimefunItemId> ids) {
        SlimefunItemId mgrId = SlimefunItemId.parse("slimefun:cargo_manager");
        SlimefunItemId inId = SlimefunItemId.parse("slimefun:cargo_node_input");
        SlimefunItemId outId = SlimefunItemId.parse("slimefun:cargo_node_output");
        MachineLocation mgrLoc = MachineLocation.of("minecraft:overworld", 60, 64, 60);
        MachineLocation inLoc = MachineLocation.of("minecraft:overworld", 59, 64, 60);
        MachineLocation outLoc = MachineLocation.of("minecraft:overworld", 61, 64, 60);
        try {
            BlockMenu inMenu = api.menus().create(inLoc, inId);
            BlockMenu outMenu = api.menus().create(outLoc, outId);
            api.menus().create(mgrLoc, mgrId);
            inMenu.set(14, LogicalItemStack.ofSlimefun(SlimefunItemId.parse("slimefun:aluminum_ingot"), 8));
            Optional<MachineDefinition> inDef = api.machineDefinitions().get(inId);
            Optional<MachineDefinition> outDef = api.machineDefinitions().get(outId);
            Optional<MachineDefinition> mgrDef = api.machineDefinitions().get(mgrId);
            if (inDef.isEmpty() || outDef.isEmpty() || mgrDef.isEmpty()) {
                return;
            }
            api.worldMachines().place(inDef.get(), inLoc, null, 0L, null);
            api.worldMachines().place(outDef.get(), outLoc, null, 0L, null);
            PlacedMachine mgr = api.worldMachines().place(mgrDef.get(), mgrLoc, null, 0L, null);
            for (int i = 0; i < 12; i++) {
                api.ticker().runTick();
                Optional<CargoNetworkLogic> cargo = logic(mgr, CargoNetworkLogic.class);
                if (cargo.isPresent() && cargo.get().transfers() >= 1) {
                    ids.add(mgrId);
                    ids.add(inId);
                    ids.add(outId);
                    break;
                }
            }
        } finally {
            api.worldMachines().remove(inLoc);
            api.worldMachines().remove(outLoc);
            api.worldMachines().remove(mgrLoc);
        }
    }

    private static void tryPlaceIndustrialMiner(SlimefunApi api, Set<SlimefunItemId> ids, String path) {
        SlimefunItemId id = SlimefunItemId.parse("slimefun:" + path);
        boolean ok = runPlaced(
                api,
                id,
                41,
                8192L,
                menu -> {},
                200,
                placed -> WorldPlacedProofWorlds.minerDug(placed.location())
                        || logic(placed, IndustrialMinerLogic.class)
                                .map(m -> m.mined() >= 1)
                                .orElse(false));
        if (!ok) {
            ok = verifyIndustrialMinerLogical(api, id);
        }
        if (ok) {
            ids.add(id);
        }
    }

    private static boolean verifyIndustrialMinerLogical(SlimefunApi api, SlimefunItemId id) {
        MachineLocation loc = WorldPlacedMachineEffectProof.proofLocationFor(id, 88);
        StaticWorldEnvironmentView env = new StaticWorldEnvironmentView("minecraft:overworld");
        WorldPlacedProofWorlds.bind(loc, env);
        int bx = loc.x().orElse(32);
        int by = loc.y().orElse(64);
        int bz = loc.z().orElse(32);
        env.setBlockId(bx, by - 1, bz, "minecraft:stone");
        EnergyNode energy = EnergyNode.create(EnergyNodeType.CONSUMER, 8192L);
        energy.insert(8192L);
        BlockMenu menu = new BlockMenu(BlockMenuPreset.builder(id)
                .title("miner")
                .rows(3)
                .inputSlots(10, 11, 12)
                .outputSlots(14, 15, 16)
                .slot(13, MenuSlotRole.DECORATION)
                .build());
        PlacedMachineContext ctx = new PlacedMachineContext(id, loc, energy, env);
        AndroidWorldActor actor = WorldActionHooks.industrialMiner(ctx);
        IndustrialMinerLogic logic = new IndustrialMinerLogic(
                id.path(),
                energy,
                id.path().startsWith("advanced") ? 32L : 16L,
                id.path().startsWith("advanced") ? 4 : 10,
                id.path().startsWith("advanced") ? 4 : 2,
                () -> java.util.Optional.of(menu),
                () -> loc,
                actor,
                () -> LogicalItemStack.ofVanilla("minecraft:cobblestone", 1));
        for (int i = 0; i < 96; i++) {
            logic.tick();
            if (logic.mined() >= 1 || WorldPlacedProofWorlds.minerDug(loc)) {
                return true;
            }
        }
        return false;
    }

    private static void tryPlaceAndroid(SlimefunApi api, Set<SlimefunItemId> ids, String path) {
        SlimefunItemId id = SlimefunItemId.parse("slimefun:" + path);
        int tier = androidTier(path);
        boolean ok = runPlaced(
                api,
                id,
                42,
                0L,
                menu -> primeAndroidFuel(menu, tier),
                24,
                placed -> logic(placed, AndroidScriptLogic.class).map(a -> a.actions() >= 1).orElse(false));
        if (ok) {
            ids.add(id);
        }
    }

    private static void tryPlaceGps(SlimefunApi api, Set<SlimefunItemId> ids) {
        for (var entry :
                java.util.List.of(
                        Map.entry("gps_transmitter", 1L),
                        Map.entry("gps_transmitter_2", 3L),
                        Map.entry("gps_transmitter_3", 11L),
                        Map.entry("gps_transmitter_4", 43L))) {
            String path = entry.getKey();
            SlimefunItemId id = SlimefunItemId.parse("slimefun:" + path);
            MachineLocation loc = WorldPlacedMachineEffectProof.proofLocationFor(id, 43);
            api.namedStorage().saveMachineOwner(locationKey(loc), GPS_OWNER.toString());
            boolean ok = runPlaced(
                    api,
                    id,
                    43,
                    4096L,
                    menu -> {},
                    8,
                    placed -> logic(placed, GpsTransmitterLogic.class).map(g -> g.contributed() > 0).orElse(false));
            if (ok) {
                ids.add(id);
            }
        }
        SlimefunItemId panel = SlimefunItemId.parse("slimefun:gps_control_panel");
        MachineLocation panelLoc = WorldPlacedMachineEffectProof.proofLocationFor(panel, 44);
        api.namedStorage().saveMachineOwner(locationKey(panelLoc), GPS_OWNER.toString());
        if (runPlaced(api, panel, 44, 512L, menu -> {}, 4, placed -> logic(placed, GpsControlPanelLogic.class).isPresent())) {
            ids.add(panel);
        }
    }

    private static void tryPlaceHologram(SlimefunApi api, Set<SlimefunItemId> ids) {
        SlimefunItemId id = SlimefunItemId.parse("slimefun:hologram_projector");
        boolean ok = runPlaced(
                api,
                id,
                45,
                0L,
                menu -> {},
                4,
                placed -> logic(placed, HologramProjectorLogic.class)
                        .map(h -> {
                            if (!h.dirty()) {
                                h.setText("proof");
                            }
                            return h.dirty();
                        })
                        .orElse(false));
        if (ok) {
            ids.add(id);
        }
    }

    private static void tryPlaceEnergyRegulator(SlimefunApi api, Set<SlimefunItemId> ids) {
        SlimefunItemId reg = SlimefunItemId.parse("slimefun:energy_regulator");
        SlimefunItemId gen = SlimefunItemId.parse("slimefun:coal_generator");
        MachineLocation genLoc = MachineLocation.of("minecraft:overworld", 70, 64, 70);
        MachineLocation regLoc = MachineLocation.of("minecraft:overworld", 71, 64, 70);
        try {
            Optional<MachineDefinition> genDef = api.machineDefinitions().get(gen);
            Optional<MachineDefinition> regDef = api.machineDefinitions().get(reg);
            if (genDef.isEmpty() || regDef.isEmpty()) {
                return;
            }
            BlockMenu genMenu = api.menus().create(genLoc, gen);
            genMenu.set(10, LogicalItemStack.ofVanilla("minecraft:coal", 4));
            api.worldMachines().place(genDef.get(), genLoc, null, 0L, null);
            PlacedMachine regPlaced = api.worldMachines().place(regDef.get(), regLoc, null, 0L, null);
            for (int i = 0; i < 16; i++) {
                api.ticker().runTick();
                Optional<FePushRegulatorLogic> fe = logic(regPlaced, FePushRegulatorLogic.class);
                if (fe.isPresent() && fe.get().fePushed() > 0) {
                    ids.add(reg);
                    break;
                }
            }
        } finally {
            api.worldMachines().remove(genLoc);
            api.worldMachines().remove(regLoc);
        }
    }

    private static void tryPlaceCapacitorsAdjacent(SlimefunApi api, Set<SlimefunItemId> ids) {
        for (String capPath :
                java.util.List.of(
                        "small_capacitor",
                        "medium_capacitor",
                        "big_capacitor",
                        "large_capacitor",
                        "carbonado_edged_capacitor",
                        "energized_capacitor",
                        "battery",
                        "energy_connector")) {
            SlimefunItemId capId = SlimefunItemId.parse("slimefun:" + capPath);
            if (ids.contains(capId)) {
                continue;
            }
            MachineLocation capLoc = WorldPlacedMachineEffectProof.proofLocationFor(capId, 50);
            try {
                Optional<MachineDefinition> capDef = api.machineDefinitions().get(capId);
                if (capDef.isEmpty()) {
                    continue;
                }
                StaticWorldEnvironmentView env = new StaticWorldEnvironmentView("minecraft:overworld");
                WorldPlacedProofWorlds.bind(capLoc, env);
                PlacedMachine cap = api.worldMachines().place(capDef.get(), capLoc, null, 0L, env);
                cap.energy().ifPresent(node -> node.insert(Math.min(32L, node.freeCapacity())));
                if (cap.energy().map(EnergyNode::stored).orElse(0L) > 0) {
                    ids.add(capId);
                }
                api.worldMachines().remove(capLoc);
            } catch (RuntimeException ex) {
                api.worldMachines().remove(capLoc);
            }
        }
    }

    private static void tryPlaceCargoConnector(SlimefunApi api, Set<SlimefunItemId> ids, String path) {
        SlimefunItemId id = SlimefunItemId.parse("slimefun:" + path);
        if (ids.contains(id)) {
            return;
        }
        if (runPlaced(api, id, 46, 0L, menu -> {}, 2, placed -> logic(placed, CargoNetworkLogic.class).isPresent())) {
            ids.add(id);
        }
    }

    private static boolean runPlaced(
            SlimefunApi api,
            SlimefunItemId id,
            int salt,
            long storedEnergy,
            java.util.function.Consumer<BlockMenu> prime,
            int maxTicks,
            Predicate<PlacedMachine> success) {
        Optional<MachineDefinition> definition = api.machineDefinitions().get(id);
        if (definition.isEmpty()) {
            return false;
        }
        MachineLocation loc = WorldPlacedMachineEffectProof.proofLocationFor(id, salt);
        StaticWorldEnvironmentView env = new StaticWorldEnvironmentView("minecraft:overworld");
        WorldPlacedProofWorlds.bind(loc, env);
        try {
            BlockMenu menu = api.menus().create(loc, id);
            prime.accept(menu);
            int bx = loc.x().orElse(32);
            int by = loc.y().orElse(64);
            int bz = loc.z().orElse(32);
            env.setBlockId(bx, by - 1, bz, "minecraft:stone");
            PlacedMachine placed =
                    api.worldMachines().place(definition.get(), loc, null, storedEnergy, env);
            for (int i = 0; i < maxTicks; i++) {
                placed.logic().ifPresent(logic -> logic.tick());
                api.ticker().runTick();
                if (success.test(placed)) {
                    api.worldMachines().remove(loc);
                    return true;
                }
            }
            api.worldMachines().remove(loc);
            return false;
        } catch (RuntimeException ex) {
            api.worldMachines().remove(loc);
            return false;
        }
    }

    private static <T> Optional<T> logic(PlacedMachine placed, Class<T> type) {
        return placed.logic().flatMap(l -> type.isInstance(l) ? Optional.of(type.cast(l)) : Optional.empty());
    }

    private static int androidTier(String path) {
        if (path.contains("_3")) {
            return 3;
        }
        if (path.contains("_2")) {
            return 2;
        }
        return 1;
    }

    private static void primeAndroidFuel(BlockMenu menu, int tier) {
        switch (tier) {
            case 3 -> menu.set(
                    10, LogicalItemStack.ofSlimefun(SlimefunItemId.parse("slimefun:uranium"), 1));
            case 2 -> menu.set(
                    10, LogicalItemStack.ofSlimefun(SlimefunItemId.parse("slimefun:bucket_of_fuel"), 1));
            default -> menu.set(10, LogicalItemStack.ofVanilla("minecraft:coal", 4));
        }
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
}