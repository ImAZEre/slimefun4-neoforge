package io.github.imazere.slimefun.api.catalog;

import java.util.ArrayList;
import java.util.List;
import io.github.imazere.slimefun.api.android.AndroidWorldActor;
import io.github.imazere.slimefun.api.catalog.gameplay.AutoEnchanterLogic;
import io.github.imazere.slimefun.api.catalog.gameplay.BlockPlacerLogic;
import io.github.imazere.slimefun.api.catalog.gameplay.EntityAssemblerLogic;
import io.github.imazere.slimefun.api.catalog.gameplay.ExpCollectorLogic;
import io.github.imazere.slimefun.api.catalog.gameplay.FluidPumpLogic;
import io.github.imazere.slimefun.api.catalog.gameplay.GrowthAcceleratorLogic;
import io.github.imazere.slimefun.api.catalog.gameplay.ProduceCollectorLogic;
import io.github.imazere.slimefun.api.catalog.gameplay.WorldActionHooks;
/** Installs in-memory world hooks for placed-machine effect verification (test / fidelity JVM). */
final class WorldPlacedProofHooks {
    private WorldPlacedProofHooks() {}

    static Scope install() {
        List<Runnable> restores = new ArrayList<>();
        installs(restores);
        return () -> restores.forEach(Runnable::run);
    }

    @FunctionalInterface
    interface Scope extends AutoCloseable {
        @Override
        default void close() {
            run();
        }

        void run();
    }

    private static void installs(List<Runnable> restores) {
        GrowthAcceleratorLogic.GrowthActor growth = WorldActionHooks.growth();
        WorldActionHooks.installGrowth(WorldPlacedProofWorlds::accelerateGrowth);
        restores.add(() -> WorldActionHooks.installGrowth(growth));

        BlockPlacerLogic.PlaceActor blockPlacer = WorldActionHooks.blockPlacer();
        WorldActionHooks.installBlockPlacer((origin, stack) -> {
            WorldPlacedProofWorlds.recordBlockPlaced(origin);
            return true;
        });
        restores.add(() -> WorldActionHooks.installBlockPlacer(blockPlacer));

        EntityAssemblerLogic.SpawnActor spawn = WorldActionHooks.entitySpawn();
        WorldActionHooks.installEntitySpawn((origin, entityId) -> {
            WorldPlacedProofWorlds.recordEntitySpawned(origin);
            return true;
        });
        restores.add(() -> WorldActionHooks.installEntitySpawn(spawn));

        ProduceCollectorLogic.AnimalProbe animals = WorldActionHooks.produceAnimals();
        WorldActionHooks.installProduceAnimals((origin, radius, kind) -> {
            WorldPlacedProofWorlds.recordProduceProbe(origin);
            return true;
        });
        restores.add(() -> WorldActionHooks.installProduceAnimals(animals));

        ExpCollectorLogic.ExpVacuum exp = WorldActionHooks.expVacuum();
        WorldActionHooks.installExpVacuum((origin, radius) -> {
            WorldPlacedProofWorlds.recordExpVacuum(origin);
            return 3;
        });
        restores.add(() -> WorldActionHooks.installExpVacuum(exp));

        FluidPumpLogic.PumpActor fluid = WorldActionHooks.fluidPump();
        WorldActionHooks.installFluidPump((origin, tank) -> {
            WorldPlacedProofWorlds.recordFluidPump(origin);
            return Math.min(500L, tank.freeCapacityMb());
        });
        restores.add(() -> WorldActionHooks.installFluidPump(fluid));

        WorldActionHooks.installIndustrialMiner(ctx -> new AndroidWorldActor() {
            @Override
            public boolean dig(AndroidWorldActor.Pos pos) {
                WorldPlacedProofWorlds.recordMinerDig(ctx.location());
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
        });
        restores.add(() -> WorldActionHooks.installIndustrialMiner(c -> AndroidWorldActor.noop()));

        AutoEnchanterLogic.EnchantTransfer enchant = WorldActionHooks.enchantTransfer();
        WorldActionHooks.installEnchantTransfer(AutoEnchanterLogic::logicalTransfer);
        restores.add(() -> WorldActionHooks.installEnchantTransfer(enchant));

        WorldActionHooks.FeNeighborPush fe = WorldActionHooks.feNeighborPush();
        WorldActionHooks.installFeNeighborPush((origin, joules) -> joules);
        restores.add(() -> WorldActionHooks.installFeNeighborPush(fe));

        WorldActionHooks.CargoChestSync cargo = WorldActionHooks.cargoChestSync();
        WorldActionHooks.installCargoChestSync((location, menu) -> 0);
        restores.add(() -> WorldActionHooks.installCargoChestSync(cargo));
    }
}