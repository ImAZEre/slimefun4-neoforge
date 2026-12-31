package io.github.imazere.slimefun.api.catalog;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.catalog.gameplay.CoreMachineBehaviors;
import io.github.imazere.slimefun.api.catalog.gameplay.CoreMachineMenus;
import io.github.imazere.slimefun.api.catalog.gameplay.EnhancedFurnaceLogic;
import io.github.imazere.slimefun.api.catalog.gameplay.FuelGeneratorLogic;
import io.github.imazere.slimefun.api.catalog.gameplay.GeoMinerLogic;
import io.github.imazere.slimefun.api.catalog.gameplay.GrowthAcceleratorLogic;
import io.github.imazere.slimefun.api.catalog.gameplay.OilPumpLogic;
import io.github.imazere.slimefun.api.catalog.gameplay.ProcessingConsumerLogic;
import io.github.imazere.slimefun.api.catalog.gameplay.MenuProcessing;
import io.github.imazere.slimefun.api.catalog.gameplay.SolarGeneratorLogic;
import io.github.imazere.slimefun.api.geo.ChunkGeoSupplies;
import io.github.imazere.slimefun.api.geo.GeoResource;
import io.github.imazere.slimefun.api.energy.EnergyNode;
import io.github.imazere.slimefun.api.energy.EnergyNodeType;
import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.machine.MachineDefinition;
import io.github.imazere.slimefun.api.machine.MachineLocation;
import io.github.imazere.slimefun.api.machine.PlacedMachine;
import io.github.imazere.slimefun.api.recipe.RecipeIngredient;
import io.github.imazere.slimefun.api.recipe.RecipeType;
import io.github.imazere.slimefun.api.recipe.SlimefunRecipe;
import io.github.imazere.slimefun.api.world.StaticWorldEnvironmentView;

/**
 * Verifies machine gameplay via {@link io.github.imazere.slimefun.api.machine.WorldMachineTracker}
 * placement + server tick scheduler (placed-world path), not isolated menu harness cycles.
 */
public final class WorldPlacedMachineEffectProof {
    private static volatile Set<SlimefunItemId> cached;

    private WorldPlacedMachineEffectProof() {}

    public static Set<SlimefunItemId> verified(SlimefunApi api) {
        Set<SlimefunItemId> hit = cached;
        if (hit != null) {
            return hit;
        }
        synchronized (WorldPlacedMachineEffectProof.class) {
            if (cached != null) {
                return cached;
            }
            WorldPlacedProofHooks.Scope proofHooks = WorldPlacedProofHooks.install();
            try {
                Set<SlimefunItemId> ids = new HashSet<>();
                CoreMachineMenus.register(api);
                CoreMachineBehaviors behaviors = CoreMachineBehaviors.register(api);
                for (SlimefunItemId machineId : behaviors.machineIds()) {
                    if (verifyFuelGeneratorPlaced(api, machineId)) {
                        ids.add(machineId);
                    }
                }
                for (var entry : behaviors.processingByMachine().entrySet()) {
                    CoreMachineBehaviors.ProcessingParams params =
                            behaviors.processingParams().get(entry.getKey());
                    if (params != null
                            && verifyProcessingPlaced(api, entry.getKey(), entry.getValue(), params)) {
                        ids.add(entry.getKey());
                    }
                }
                for (SlimefunItemId furnaceId : behaviors.furnaceByMachine().keySet()) {
                    if (verifyFurnacePlaced(api, furnaceId)) {
                        ids.add(furnaceId);
                    }
                }
                verifyArmorAutoCrafterPlaced(api, ids);
                verifyGeoOilSolarGrowth(api, ids);
                WorldPlacedDedicatedEffectProof.contribute(api, ids);
                cached = Set.copyOf(ids);
                return cached;
            } finally {
                proofHooks.run();
                WorldPlacedProofWorlds.clear();
            }
        }
    }

    private static void verifyGeoOilSolarGrowth(SlimefunApi api, Set<SlimefunItemId> ids) {
        if (verifyOilPumpPlaced(api)) {
            ids.add(SlimefunItemId.parse("slimefun:oil_pump"));
            ids.add(SlimefunItemId.parse("slimefun:bucket_of_oil"));
        }
        if (verifyGeoMinerPlaced(api)) {
            ids.add(SlimefunItemId.parse("slimefun:geo_miner"));
        }
        for (String path :
                java.util.List.of("solar_generator", "solar_generator_2", "solar_generator_3", "solar_generator_4")) {
            SlimefunItemId id = SlimefunItemId.parse("slimefun:" + path);
            if (verifySolarPlaced(api, id)) {
                ids.add(id);
            }
        }
        for (String path : java.util.List.of(
                "crop_growth_accelerator",
                "crop_growth_accelerator_2",
                "tree_growth_accelerator",
                "animal_growth_accelerator")) {
            SlimefunItemId id = SlimefunItemId.parse("slimefun:" + path);
            if (verifyGrowthAcceleratorPlaced(api, id)) {
                ids.add(id);
            }
        }
    }

    private static boolean verifyFuelGeneratorPlaced(SlimefunApi api, SlimefunItemId machineId) {
        Optional<MachineDefinition> definition = api.machineDefinitions().get(machineId);
        if (definition.isEmpty() || definition.get().energyType().orElse(null) != EnergyNodeType.GENERATOR) {
            return false;
        }
        MachineLocation loc = proofLocation(machineId, 0);
        try {
            BlockMenu menu = api.menus().create(loc, machineId);
            boolean primed = false;
            for (LogicalItemStack fuel : fuelStacksFor(machineId)) {
                menu.set(10, fuel);
                primed = true;
                break;
            }
            if (!primed) {
                api.worldMachines().remove(loc);
                return false;
            }
            PlacedMachine placed = api.worldMachines()
                    .place(
                            definition.get(),
                            loc,
                            null,
                            0L,
                            new StaticWorldEnvironmentView("minecraft:overworld"));
            long before = placed.energy().map(EnergyNode::stored).orElse(0L);
            for (int i = 0; i < 12; i++) {
                api.ticker().runTick();
            }
            long after = placed.energy().map(EnergyNode::stored).orElse(0L);
            boolean fueled = placed.logic().flatMap(logic -> logic instanceof FuelGeneratorLogic g ? Optional.of(g) : Optional.empty()).isPresent()
                    && after > before;
            api.worldMachines().remove(loc);
            return fueled;
        } catch (RuntimeException ex) {
            api.worldMachines().remove(loc);
            return false;
        }
    }

    private static boolean verifyProcessingPlaced(
            SlimefunApi api,
            SlimefunItemId machineId,
            RecipeType recipeType,
            CoreMachineBehaviors.ProcessingParams params) {
        Optional<MachineDefinition> definition = api.machineDefinitions().get(machineId);
        if (definition.isEmpty()) {
            return false;
        }
        int maxTicks = Math.max(120, params.ticksPerCycle() * 16);
        int attempt = 0;
        for (SlimefunRecipe recipe : api.recipes().recipes()) {
            if (!recipe.type().equals(recipeType)) {
                continue;
            }
            MachineLocation loc = proofLocation(machineId, attempt++);
            try {
                BlockMenu menu = api.menus().create(loc, machineId);
                if (!primeMenu(menu, recipe)) {
                    api.worldMachines().remove(loc);
                    continue;
                }
                if (MenuProcessing.findRecipe(api.recipes(), recipeType, menu).isEmpty()) {
                    api.worldMachines().remove(loc);
                    continue;
                }
                PlacedMachine placed = api.worldMachines()
                        .place(
                                definition.get(),
                                loc,
                                null,
                                params.capacity(),
                                new StaticWorldEnvironmentView("minecraft:overworld"));
                for (int i = 0; i < maxTicks; i++) {
                    api.ticker().runTick();
                    Optional<ProcessingConsumerLogic> proc = placed.logic()
                            .flatMap(logic -> logic instanceof ProcessingConsumerLogic pcl ? Optional.of(pcl) : Optional.empty());
                    if (proc.isPresent() && proc.get().crafted() >= 1) {
                        api.worldMachines().remove(loc);
                        return true;
                    }
                }
                api.worldMachines().remove(loc);
            } catch (RuntimeException ex) {
                api.worldMachines().remove(loc);
            }
        }
        return false;
    }

    private static void verifyArmorAutoCrafterPlaced(SlimefunApi api, Set<SlimefunItemId> ids) {
        SlimefunItemId machineId = SlimefunItemId.parse("slimefun:armor_auto_crafter");
        if (ids.contains(machineId)) {
            return;
        }
        Optional<MachineDefinition> definition = api.machineDefinitions().get(machineId);
        if (definition.isEmpty()) {
            return;
        }
        MachineLocation loc = proofLocation(machineId, 99);
        try {
            BlockMenu menu = api.menus().create(loc, machineId);
            int[] grid = {10, 11, 12, 19, 20, 21, 28, 29, 30};
            menu.set(grid[3], LogicalItemStack.ofSlimefun(SlimefunItemId.parse("slimefun:chain"), 1));
            menu.set(grid[5], LogicalItemStack.ofSlimefun(SlimefunItemId.parse("slimefun:chain"), 1));
            menu.set(grid[6], LogicalItemStack.ofSlimefun(SlimefunItemId.parse("slimefun:chain"), 1));
            menu.set(grid[8], LogicalItemStack.ofSlimefun(SlimefunItemId.parse("slimefun:chain"), 1));
            PlacedMachine placed = api.worldMachines()
                    .place(
                            definition.get(),
                            loc,
                            null,
                            512L,
                            new StaticWorldEnvironmentView("minecraft:overworld"));
            for (int i = 0; i < 48; i++) {
                api.ticker().runTick();
                Optional<ProcessingConsumerLogic> proc = placed.logic()
                        .flatMap(logic -> logic instanceof ProcessingConsumerLogic pcl ? Optional.of(pcl) : Optional.empty());
                if (proc.isPresent() && proc.get().crafted() >= 1) {
                    ids.add(machineId);
                    break;
                }
            }
            api.worldMachines().remove(loc);
        } catch (RuntimeException ex) {
            api.worldMachines().remove(loc);
        }
    }

    private static boolean primeMenu(BlockMenu menu, SlimefunRecipe recipe) {
        List<Integer> slots = MenuProcessing.inputSlotIndices(menu);
        if (recipe.ingredients().size() == 9 && slots.size() >= 9) {
            boolean placed = false;
            for (int i = 0; i < 9; i++) {
                RecipeIngredient ing = recipe.ingredients().get(i);
                if (ing.isEmptySlot()) {
                    continue;
                }
                LogicalItemStack req = ing.required();
                int count = Math.max(ing.count(), req.count());
                if (req.slimefunId().isPresent()) {
                    menu.set(slots.get(i), LogicalItemStack.ofSlimefun(req.slimefunId().get(), count));
                    placed = true;
                } else if (req.vanillaItemId().isPresent()) {
                    menu.set(slots.get(i), LogicalItemStack.ofVanilla(req.vanillaItemId().get(), count));
                    placed = true;
                } else {
                    return false;
                }
            }
            return placed;
        }
        int idx = 0;
        for (RecipeIngredient ing : recipe.ingredients()) {
            if (ing.isEmptySlot()) {
                continue;
            }
            if (idx >= slots.size()) {
                return false;
            }
            LogicalItemStack req = ing.required();
            int count = Math.max(ing.count(), req.count());
            int slot = slots.get(idx++);
            if (req.slimefunId().isPresent()) {
                menu.set(slot, LogicalItemStack.ofSlimefun(req.slimefunId().get(), count));
            } else if (req.vanillaItemId().isPresent()) {
                menu.set(slot, LogicalItemStack.ofVanilla(req.vanillaItemId().get(), count));
            } else {
                return false;
            }
        }
        return idx > 0;
    }

    private static java.util.List<LogicalItemStack> fuelStacksFor(SlimefunItemId machineId) {
        return switch (machineId.path()) {
            case "bio_reactor" ->
                    java.util.List.of(LogicalItemStack.ofSlimefun(SlimefunItemId.parse("slimefun:wheat_flour"), 8));
            case "combustion_reactor" ->
                    java.util.List.of(LogicalItemStack.ofSlimefun(SlimefunItemId.parse("slimefun:carbon"), 4));
            case "lava_generator", "lava_generator_2" ->
                    java.util.List.of(LogicalItemStack.ofVanilla("minecraft:lava_bucket", 1));
            case "magnesium_generator" ->
                    java.util.List.of(LogicalItemStack.ofSlimefun(SlimefunItemId.parse("slimefun:magnesium"), 12));
            default -> java.util.List.of(LogicalItemStack.ofVanilla("minecraft:coal", 2));
        };
    }

    private static boolean verifyFurnacePlaced(SlimefunApi api, SlimefunItemId furnaceId) {
        Optional<MachineDefinition> definition = api.machineDefinitions().get(furnaceId);
        if (definition.isEmpty()) {
            return false;
        }
        int attempt = 0;
        for (SlimefunRecipe recipe : api.recipes().recipes()) {
            if (!recipe.type().equals(RecipeType.SMELTERY)) {
                continue;
            }
            MachineLocation loc = proofLocation(furnaceId, 7 + attempt++);
            try {
                BlockMenu menu = api.menus().create(loc, furnaceId);
                Optional<RecipeIngredient> input = recipe.ingredients().stream()
                        .filter(i -> !i.isEmptySlot())
                        .findFirst();
                if (input.isEmpty()) {
                    continue;
                }
                LogicalItemStack req = input.get().required();
                int count = Math.max(input.get().count(), req.count());
                if (req.slimefunId().isPresent()) {
                    menu.set(10, LogicalItemStack.ofSlimefun(req.slimefunId().get(), count));
                } else if (req.vanillaItemId().isPresent()) {
                    menu.set(10, LogicalItemStack.ofVanilla(req.vanillaItemId().get(), count));
                } else {
                    continue;
                }
                menu.set(11, LogicalItemStack.ofVanilla("minecraft:coal", 8));
                PlacedMachine placed = api.worldMachines()
                        .place(
                                definition.get(),
                                loc,
                                null,
                                256L,
                                new StaticWorldEnvironmentView("minecraft:overworld"));
                for (int i = 0; i < 80; i++) {
                    api.ticker().runTick();
                    Optional<EnhancedFurnaceLogic> furnace = placed.logic()
                            .flatMap(l -> l instanceof EnhancedFurnaceLogic ef ? Optional.of(ef) : Optional.empty());
                    if (furnace.isPresent() && furnace.get().crafted() >= 1) {
                        api.worldMachines().remove(loc);
                        return true;
                    }
                }
                api.worldMachines().remove(loc);
            } catch (RuntimeException ex) {
                api.worldMachines().remove(loc);
            }
        }
        return false;
    }

    private static boolean verifyOilPumpPlaced(SlimefunApi api) {
        SlimefunItemId pumpId = SlimefunItemId.parse("slimefun:oil_pump");
        Optional<MachineDefinition> definition = api.machineDefinitions().get(pumpId);
        if (definition.isEmpty()) {
            return false;
        }
        MachineLocation loc = proofLocation(pumpId, 3);
        int chunkX = loc.x().orElse(32) >> 4;
        int chunkZ = loc.z().orElse(32) >> 4;
        ChunkGeoSupplies.ChunkKey chunk =
                new ChunkGeoSupplies.ChunkKey("minecraft:overworld", chunkX, chunkZ);
        api.geoSupplies()
                .markScanned(
                        chunk,
                        api.geo(),
                        GeoResource.Dimension.OVERWORLD,
                        java.util.Optional.of("minecraft:desert"));
        api.geoSupplies().set(chunk, OilPumpLogic.OIL_KEY, 16);
        try {
            BlockMenu menu = api.menus().create(loc, pumpId);
            menu.set(10, LogicalItemStack.ofVanilla("minecraft:bucket", 1));
            PlacedMachine placed = api.worldMachines()
                    .place(
                            definition.get(),
                            loc,
                            null,
                            1024L,
                            new StaticWorldEnvironmentView("minecraft:overworld"));
            for (int i = 0; i < OilPumpLogic.PROCESSING_TIME + 8; i++) {
                api.ticker().runTick();
                Optional<OilPumpLogic> pump = placed.logic()
                        .flatMap(l -> l instanceof OilPumpLogic o ? Optional.of(o) : Optional.empty());
                if (pump.isPresent() && pump.get().pumped() >= 1) {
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

    private static boolean verifyGeoMinerPlaced(SlimefunApi api) {
        SlimefunItemId minerId = SlimefunItemId.parse("slimefun:geo_miner");
        Optional<MachineDefinition> definition = api.machineDefinitions().get(minerId);
        if (definition.isEmpty()) {
            return false;
        }
        MachineLocation loc = proofLocation(minerId, 4);
        int chunkX = loc.x().orElse(32) >> 4;
        int chunkZ = loc.z().orElse(32) >> 4;
        ChunkGeoSupplies.ChunkKey chunk =
                new ChunkGeoSupplies.ChunkKey("minecraft:overworld", chunkX, chunkZ);
        api.geoSupplies().markScanned(chunk, api.geo(), GeoResource.Dimension.OVERWORLD);
        for (GeoResource resource : api.geo().all()) {
            api.geoSupplies()
                    .set(
                            chunk,
                            resource.key(),
                            Math.max(
                                    4,
                                    resource.supplyFor(GeoResource.Dimension.OVERWORLD, java.util.Optional.empty())));
        }
        try {
            api.menus().create(loc, minerId);
            PlacedMachine placed = api.worldMachines()
                    .place(
                            definition.get(),
                            loc,
                            null,
                            1024L,
                            new StaticWorldEnvironmentView("minecraft:overworld"));
            for (int i = 0; i < GeoMinerLogic.PROCESSING_TIME + 8; i++) {
                api.ticker().runTick();
                Optional<GeoMinerLogic> miner = placed.logic()
                        .flatMap(l -> l instanceof GeoMinerLogic g ? Optional.of(g) : Optional.empty());
                if (miner.isPresent() && miner.get().mined() >= 1) {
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

    private static boolean verifySolarPlaced(SlimefunApi api, SlimefunItemId solarId) {
        Optional<MachineDefinition> definition = api.machineDefinitions().get(solarId);
        if (definition.isEmpty()) {
            return false;
        }
        MachineLocation loc = proofLocation(solarId, 5);
        int x = loc.x().orElse(32);
        int y = loc.y().orElse(64);
        int z = loc.z().orElse(32);
        StaticWorldEnvironmentView env = new StaticWorldEnvironmentView("minecraft:overworld");
        env.setCell(x, y, z, StaticWorldEnvironmentView.Cell.EMPTY.withSeeSky(true).withLight(15));
        try {
            api.menus().create(loc, solarId);
            PlacedMachine placed = api.worldMachines().place(definition.get(), loc, null, 0L, env);
            long before = placed.energy().map(EnergyNode::stored).orElse(0L);
            for (int i = 0; i < 4; i++) {
                api.ticker().runTick();
            }
            long after = placed.energy().map(EnergyNode::stored).orElse(0L);
            Optional<SolarGeneratorLogic> solar = placed.logic()
                    .flatMap(l -> l instanceof SolarGeneratorLogic s ? Optional.of(s) : Optional.empty());
            boolean ok = solar.isPresent() && solar.get().generated() > 0 && after > before;
            api.worldMachines().remove(loc);
            return ok;
        } catch (RuntimeException ex) {
            api.worldMachines().remove(loc);
            return false;
        }
    }

    private static boolean verifyGrowthAcceleratorPlaced(SlimefunApi api, SlimefunItemId id) {
        Optional<MachineDefinition> definition = api.machineDefinitions().get(id);
        if (definition.isEmpty()) {
            return false;
        }
        MachineLocation loc = proofLocation(id, 8);
        int x = loc.x().orElse(32);
        int y = loc.y().orElse(64);
        int z = loc.z().orElse(32);
        StaticWorldEnvironmentView env = new StaticWorldEnvironmentView("minecraft:overworld");
        env.setBlockId(x + 1, y, z, "minecraft:wheat@age=1");
        WorldPlacedProofWorlds.bind(loc, env);
        try {
            api.menus().create(loc, id);
            PlacedMachine placed = api.worldMachines().place(definition.get(), loc, null, 1024L, env);
            for (int i = 0; i < 16; i++) {
                api.ticker().runTick();
                Optional<GrowthAcceleratorLogic> growth = placed.logic()
                        .flatMap(l -> l instanceof GrowthAcceleratorLogic g ? Optional.of(g) : Optional.empty());
                if (growth.isPresent() && growth.get().accelerated() >= 1) {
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

    static MachineLocation proofLocationFor(SlimefunItemId machineId, int salt) {
        int h = machineId.path().hashCode() ^ (salt * 31);
        return MachineLocation.of("minecraft:overworld", 32 + (h & 0x7F), 64, 32 + ((h >>> 7) & 0x7F));
    }

    private static MachineLocation proofLocation(SlimefunItemId machineId, int salt) {
        return proofLocationFor(machineId, salt);
    }

    /** Test-only reset when SlimefunApi graphs change within the same JVM. */
    static void clearCacheForTests() {
        cached = null;
    }
}