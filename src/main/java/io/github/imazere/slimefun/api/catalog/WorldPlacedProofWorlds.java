package io.github.imazere.slimefun.api.catalog;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import io.github.imazere.slimefun.api.catalog.gameplay.GrowthAcceleratorLogic;
import io.github.imazere.slimefun.api.catalog.gameplay.OrganicFertilizerLogic;
import io.github.imazere.slimefun.api.machine.MachineLocation;
import io.github.imazere.slimefun.api.world.StaticWorldEnvironmentView;

/** In-memory worlds keyed by {@link MachineLocation} for placed-machine effect proofs. */
final class WorldPlacedProofWorlds {
    private static final Map<MachineLocation, StaticWorldEnvironmentView> BY_LOCATION = new ConcurrentHashMap<>();

    private WorldPlacedProofWorlds() {}

    static void bind(MachineLocation location, StaticWorldEnvironmentView world) {
        BY_LOCATION.put(location, world);
    }

    static void clear() {
        BY_LOCATION.clear();
    }

    static int accelerateGrowth(MachineLocation origin, int radius, GrowthAcceleratorLogic.Mode mode) {
        StaticWorldEnvironmentView world = BY_LOCATION.get(origin);
        if (world == null || mode != GrowthAcceleratorLogic.Mode.CROP) {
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