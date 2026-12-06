package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import io.github.imazere.slimefun.api.energy.EnergyNode;
import io.github.imazere.slimefun.api.geo.ChunkGeoSupplies;
import io.github.imazere.slimefun.api.geo.GeoResource;
import io.github.imazere.slimefun.api.geo.GeoResourceRegistry;
import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.machine.MachineLocation;
import io.github.imazere.slimefun.api.tick.TickingMachine;

/**
 * GEO Miner ticker mirroring upstream {@code GEOMiner} (energy + chunk supplies + PROCESSING_TIME).
 */
public final class GeoMinerLogic implements TickingMachine {
    /** Upstream {@code GEOMiner.PROCESSING_TIME}. */
    public static final int PROCESSING_TIME = 14;

    private final String name;
    private final EnergyNode energy;
    private final long energyPerTick;
    private final int processingSpeed;
    private final GeoResourceRegistry resources;
    private final ChunkGeoSupplies supplies;
    private final Supplier<Optional<BlockMenu>> menu;
    private final Supplier<MachineLocation> location;
    private final Supplier<GeoResource.Dimension> dimension;
    private int progress;
    private GeoResource active;
    private int mined;
    private boolean needsScan;

    public GeoMinerLogic(
            String name,
            EnergyNode energy,
            long energyPerTick,
            int processingSpeed,
            GeoResourceRegistry resources,
            ChunkGeoSupplies supplies,
            Supplier<Optional<BlockMenu>> menu,
            Supplier<MachineLocation> location,
            Supplier<GeoResource.Dimension> dimension) {
        this.name = Objects.requireNonNull(name, "name");
        this.energy = Objects.requireNonNull(energy, "energy");
        this.energyPerTick = energyPerTick;
        this.processingSpeed = Math.max(1, processingSpeed);
        this.resources = Objects.requireNonNull(resources, "resources");
        this.supplies = Objects.requireNonNull(supplies, "supplies");
        this.menu = Objects.requireNonNull(menu, "menu");
        this.location = Objects.requireNonNull(location, "location");
        this.dimension = Objects.requireNonNull(dimension, "dimension");
    }

    public String name() {
        return name;
    }

    public int mined() {
        return mined;
    }

    public boolean needsScan() {
        return needsScan;
    }

    public Optional<GeoResource> active() {
        return Optional.ofNullable(active);
    }

    public int progress() {
        return progress;
    }

    @Override
    public int tick() {
        Optional<BlockMenu> live = menu.get();
        if (live.isEmpty()) {
            return 0;
        }
        BlockMenu blockMenu = live.get();
        MachineLocation loc = location.get();
        String dimensionKey = loc.dimension().orElse("minecraft:overworld");
        int chunkX = loc.x().orElse(0) >> 4;
        int chunkZ = loc.z().orElse(0) >> 4;
        ChunkGeoSupplies.ChunkKey chunk = new ChunkGeoSupplies.ChunkKey(dimensionKey, chunkX, chunkZ);

        if (active != null) {
            if (energy.extract(energyPerTick) < energyPerTick) {
                return 0;
            }
            progress += processingSpeed;
            if (progress < PROCESSING_TIME) {
                return 1;
            }
            LogicalItemStack result = LogicalItemStack.ofSlimefun(active.itemId(), 1);
            if (MenuProcessing.insertOutput(blockMenu, result) != 0) {
                // Output full — keep operation until space frees.
                progress = PROCESSING_TIME;
                return 1;
            }
            mined++;
            active = null;
            progress = 0;
            return 1;
        }

        if (!supplies.isScanned(chunk)) {
            needsScan = true;
            return 0;
        }
        needsScan = false;

        for (GeoResource resource : resources.geoMinerResources()) {
            var optional = supplies.get(chunk, resource.key());
            if (optional.isEmpty()) {
                needsScan = true;
                return 0;
            }
            if (optional.getAsInt() <= 0) {
                continue;
            }
            if (!MenuProcessing.canFitOutput(blockMenu, resource.itemId(), 1)) {
                return 0;
            }
            if (!supplies.consumeOne(chunk, resource.key())) {
                continue;
            }
            active = resource;
            progress = 0;
            return 1;
        }
        return 0;
    }
}
