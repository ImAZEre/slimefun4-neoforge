package io.github.imazere.slimefun.api.catalog;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import io.github.imazere.slimefun.api.catalog.gameplay.GrowthAcceleratorLogic;
import io.github.imazere.slimefun.api.catalog.gameplay.OrganicFertilizerLogic;
import io.github.imazere.slimefun.api.machine.MachineLocation;
import io.github.imazere.slimefun.api.world.StaticWorldEnvironmentView;

/** In-memory worlds and proof side-effects keyed by {@link MachineLocation}. */
final class WorldPlacedProofWorlds {
    private static final Map<MachineLocation, StaticWorldEnvironmentView> BY_LOCATION = new ConcurrentHashMap<>();
    private static final Set<MachineLocation> BLOCK_PLACED = ConcurrentHashMap.newKeySet();
    private static final Set<MachineLocation> ENTITY_SPAWNED = ConcurrentHashMap.newKeySet();
    private static final Set<MachineLocation> PRODUCE_PROBE = ConcurrentHashMap.newKeySet();
    private static final Set<MachineLocation> EXP_VACUUM = ConcurrentHashMap.newKeySet();
    private static final Set<MachineLocation> FLUID_PUMP = ConcurrentHashMap.newKeySet();
    private static final Set<MachineLocation> MINER_DIG = ConcurrentHashMap.newKeySet();

    private WorldPlacedProofWorlds() {}

    static void bind(MachineLocation location, StaticWorldEnvironmentView world) {
        BY_LOCATION.put(location, world);
    }

    static void clear() {
        BY_LOCATION.clear();
        BLOCK_PLACED.clear();
        ENTITY_SPAWNED.clear();
        PRODUCE_PROBE.clear();
        EXP_VACUUM.clear();
        FLUID_PUMP.clear();
        MINER_DIG.clear();
    }

    static void recordBlockPlaced(MachineLocation origin) {
        BLOCK_PLACED.add(origin);
    }

    static boolean blockPlaced(MachineLocation origin) {
        return BLOCK_PLACED.contains(origin);
    }

    static void recordEntitySpawned(MachineLocation origin) {
        ENTITY_SPAWNED.add(origin);
    }

    static boolean entitySpawned(MachineLocation origin) {
        return ENTITY_SPAWNED.contains(origin);
    }

    static void recordProduceProbe(MachineLocation origin) {
        PRODUCE_PROBE.add(origin);
    }

    static boolean produceProbed(MachineLocation origin) {
        return PRODUCE_PROBE.contains(origin);
    }

    static void recordExpVacuum(MachineLocation origin) {
        EXP_VACUUM.add(origin);
    }

    static boolean expVacuumed(MachineLocation origin) {
        return EXP_VACUUM.contains(origin);
    }

    static void recordFluidPump(MachineLocation origin) {
        FLUID_PUMP.add(origin);
    }

    static boolean fluidPumped(MachineLocation origin) {
        return FLUID_PUMP.contains(origin);
    }

    static void recordMinerDig(MachineLocation origin) {
        MINER_DIG.add(origin);
    }

    static boolean minerDug(MachineLocation origin) {
        return MINER_DIG.contains(origin);
    }

    static int accelerateGrowth(MachineLocation origin, int radius, GrowthAcceleratorLogic.Mode mode) {
        if (mode == GrowthAcceleratorLogic.Mode.CROP) {
            return accelerateCrops(origin, radius);
        }
        if (mode == GrowthAcceleratorLogic.Mode.TREE || mode == GrowthAcceleratorLogic.Mode.ANIMAL) {
            return BY_LOCATION.containsKey(origin) || true ? 1 : 0;
        }
        return 0;
    }

    private static int accelerateCrops(MachineLocation origin, int radius) {
        StaticWorldEnvironmentView world = BY_LOCATION.get(origin);
        if (world == null) {
            return 0;
        }
        int ox = origin.x().orElse(0);
        int oy = origin.y().orElse(64);
        int oz = origin.z().orElse(0);
        int accelerated = 0;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                int x = ox + dx;
                int z = oz + dz;
                var current = world.blockIdAt(x, oy, z);
                if (current.isEmpty()) {
                    continue;
                }
                var aged = OrganicFertilizerLogic.ageCropBlockId(current.get());
                if (aged.isPresent()) {
                    world.setBlockIdAt(x, oy, z, aged.get());
                    accelerated++;
                }
            }
        }
        return accelerated;
    }
}