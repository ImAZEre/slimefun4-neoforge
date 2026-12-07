package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.function.Function;

import io.github.imazere.slimefun.api.android.AndroidWorldActor;
import io.github.imazere.slimefun.api.machine.MachineLocation;
import io.github.imazere.slimefun.api.machine.PlacedMachineContext;

/**
 * Installable world-side hooks so logical machine factories stay free of NeoForge types.
 */
public final class WorldActionHooks {
    private static volatile BlockPlacerLogic.PlaceActor blockPlacer = (origin, stack) -> false;
    private static volatile Function<PlacedMachineContext, AndroidWorldActor> industrialMiner =
            ctx -> AndroidWorldActor.noop();
    private static volatile AutoEnchanterLogic.EnchantTransfer enchantTransfer =
            AutoEnchanterLogic::logicalTransfer;
    private static volatile EntityAssemblerLogic.SpawnActor entitySpawn = (origin, entityId) -> false;
    private static volatile GrowthAcceleratorLogic.GrowthActor growth =
            (origin, radius, mode) -> 0;
    private static volatile FluidPumpLogic.PumpActor fluidPump = (origin, tank) -> 0L;
    private static volatile FeNeighborPush feNeighborPush = (origin, joules) -> 0L;
    private static volatile CargoChestSync cargoChestSync = (location, menu) -> 0;
    private static volatile ProduceCollectorLogic.AnimalProbe produceAnimals =
            (origin, radius, kind) -> false;
    private static volatile ExpCollectorLogic.ExpVacuum expVacuum = (origin, radius) -> 0;

    @FunctionalInterface
    public interface FeNeighborPush {
        /** Push up to {@code joules} into adjacent non-SF FE handlers; return joules accepted. */
        long push(MachineLocation origin, long joules);
    }

    @FunctionalInterface
    public interface CargoChestSync {
        /** Pull/push between connector menu and adjacent vanilla chests; return stacks moved. */
        int sync(MachineLocation location, io.github.imazere.slimefun.api.inventory.BlockMenu menu);
    }

    private WorldActionHooks() {}

    public static void installBlockPlacer(BlockPlacerLogic.PlaceActor actor) {
        blockPlacer = actor == null ? (origin, stack) -> false : actor;
    }

    public static void installIndustrialMiner(Function<PlacedMachineContext, AndroidWorldActor> factory) {
        industrialMiner = factory == null ? ctx -> AndroidWorldActor.noop() : factory;
    }

    public static void installEnchantTransfer(AutoEnchanterLogic.EnchantTransfer transfer) {
        enchantTransfer = transfer == null ? AutoEnchanterLogic::logicalTransfer : transfer;
    }

    public static void installEntitySpawn(EntityAssemblerLogic.SpawnActor actor) {
        entitySpawn = actor == null ? (origin, entityId) -> false : actor;
    }

    public static void installGrowth(GrowthAcceleratorLogic.GrowthActor actor) {
        growth = actor == null ? (origin, radius, mode) -> 0 : actor;
    }

    public static void installFluidPump(FluidPumpLogic.PumpActor actor) {
        fluidPump = actor == null ? (origin, tank) -> 0L : actor;
    }

    public static void installFeNeighborPush(FeNeighborPush push) {
        feNeighborPush = push == null ? (origin, joules) -> 0L : push;
    }

    public static void installCargoChestSync(CargoChestSync sync) {
        cargoChestSync = sync == null ? (location, menu) -> 0 : sync;
    }

    public static void installProduceAnimals(ProduceCollectorLogic.AnimalProbe probe) {
        produceAnimals = probe == null ? (origin, radius, kind) -> false : probe;
    }

    public static void installExpVacuum(ExpCollectorLogic.ExpVacuum vacuum) {
        expVacuum = vacuum == null ? (origin, radius) -> 0 : vacuum;
    }

    public static BlockPlacerLogic.PlaceActor blockPlacer() {
        return blockPlacer;
    }

    public static AndroidWorldActor industrialMiner(PlacedMachineContext ctx) {
        return industrialMiner.apply(ctx);
    }

    public static AutoEnchanterLogic.EnchantTransfer enchantTransfer() {
        return enchantTransfer;
    }

    public static EntityAssemblerLogic.SpawnActor entitySpawn() {
        return entitySpawn;
    }

    public static GrowthAcceleratorLogic.GrowthActor growth() {
        return growth;
    }

    public static FluidPumpLogic.PumpActor fluidPump() {
        return fluidPump;
    }

    public static FeNeighborPush feNeighborPush() {
        return feNeighborPush;
    }

    public static CargoChestSync cargoChestSync() {
        return cargoChestSync;
    }

    public static ProduceCollectorLogic.AnimalProbe produceAnimals() {
        return produceAnimals;
    }

    public static ExpCollectorLogic.ExpVacuum expVacuum() {
        return expVacuum;
    }
}
