package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import io.github.imazere.slimefun.api.energy.EnergyNode;
import io.github.imazere.slimefun.api.geo.ChunkGeoSupplies;
import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.inventory.MenuSlotRole;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.machine.MachineLocation;
import io.github.imazere.slimefun.api.tick.TickingMachine;

/**
 * Oil pump ticker mirroring upstream {@code OilPump} (bucket in → oil bucket out, GEO oil supply).
 */
public final class OilPumpLogic implements TickingMachine {
    /** Upstream machine recipe ticks (26). */
    public static final int PROCESSING_TIME = 26;

    public static final String OIL_KEY = "oil";
    public static final String EMPTY_BUCKET = "minecraft:bucket";

    private final String name;
    private final EnergyNode energy;
    private final long energyPerTick;
    private final ChunkGeoSupplies supplies;
    private final Supplier<Optional<BlockMenu>> menu;
    private final Supplier<MachineLocation> location;
    private final SlimefunItemId oilBucketId;
    private int progress;
    private int pumped;
    private boolean needsScan;

    public OilPumpLogic(
            String name,
            EnergyNode energy,
            long energyPerTick,
            ChunkGeoSupplies supplies,
            Supplier<Optional<BlockMenu>> menu,
            Supplier<MachineLocation> location) {
        this(
                name,
                energy,
                energyPerTick,
                supplies,
                menu,
                location,
                SlimefunItemId.parse("slimefun:bucket_of_oil"));
    }

    public OilPumpLogic(
            String name,
            EnergyNode energy,
            long energyPerTick,
            ChunkGeoSupplies supplies,
            Supplier<Optional<BlockMenu>> menu,
            Supplier<MachineLocation> location,
            SlimefunItemId oilBucketId) {
        this.name = Objects.requireNonNull(name, "name");
        this.energy = Objects.requireNonNull(energy, "energy");
        this.energyPerTick = energyPerTick;
        this.supplies = Objects.requireNonNull(supplies, "supplies");
        this.menu = Objects.requireNonNull(menu, "menu");
        this.location = Objects.requireNonNull(location, "location");
        this.oilBucketId = Objects.requireNonNull(oilBucketId, "oilBucketId");
    }

    public String name() {
        return name;
    }

    public int pumped() {
        return pumped;
    }

    public boolean needsScan() {
        return needsScan;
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

        if (!supplies.isScanned(chunk)) {
            needsScan = true;
            progress = 0;
            return 0;
        }
        needsScan = false;

        if (progress > 0) {
            if (energy.extract(energyPerTick) < energyPerTick) {
                return 0;
            }
            progress++;
            if (progress < PROCESSING_TIME) {
                return 1;
            }
            if (!MenuProcessing.canFitOutput(blockMenu, oilBucketId, 1)) {
                progress = PROCESSING_TIME;
                return 1;
            }
            MenuProcessing.insertOutput(blockMenu, LogicalItemStack.ofSlimefun(oilBucketId, 1));
            pumped++;
            progress = 0;
            return 1;
        }

        OptionalIntSlot bucket = findEmptyBucket(blockMenu);
        if (bucket.isEmpty()) {
            return 0;
        }
        var oilLeft = supplies.get(chunk, OIL_KEY);
        if (oilLeft.isEmpty()) {
            needsScan = true;
            return 0;
        }
        if (oilLeft.getAsInt() <= 0) {
            // Upstream ejects empty buckets when oil is depleted to avoid busy-looping.
            ejectBucket(blockMenu, bucket.slot());
            return 0;
        }
        if (!MenuProcessing.canFitOutput(blockMenu, oilBucketId, 1)) {
            return 0;
        }
        if (energy.extract(energyPerTick) < energyPerTick) {
            return 0;
        }
        if (!supplies.consumeOne(chunk, OIL_KEY)) {
            return 0;
        }
        consumeOne(blockMenu, bucket.slot());
        progress = 1;
        return 1;
    }

    private static void consumeOne(BlockMenu menu, int slot) {
        LogicalItemStack stack = menu.get(slot);
        int left = stack.count() - 1;
        menu.set(slot, left <= 0 ? LogicalItemStack.EMPTY : stack.withCount(left));
    }

    private static void ejectBucket(BlockMenu menu, int slot) {
        LogicalItemStack stack = menu.get(slot);
        if (stack.isEmpty()) {
            return;
        }
        if (MenuProcessing.insertOutput(menu, stack) == 0) {
            menu.clear(slot);
        }
    }

    private static OptionalIntSlot findEmptyBucket(BlockMenu menu) {
        for (int i = 0; i < menu.size(); i++) {
            MenuSlotRole role = menu.preset().slot(i).orElseThrow().role();
            if (role != MenuSlotRole.INPUT && role != MenuSlotRole.BOTH) {
                continue;
            }
            LogicalItemStack stack = menu.get(i);
            if (stack.isEmpty()) {
                continue;
            }
            Optional<String> vanilla = stack.vanillaItemId();
            if (vanilla.isPresent() && EMPTY_BUCKET.equals(vanilla.get())) {
                return new OptionalIntSlot(i);
            }
            // Slimefun-only menus may store buckets as vanilla id only; also accept empty name.
            if (vanilla.isEmpty()
                    && stack.slimefunId().isEmpty()
                    && stack.toString().contains("bucket")) {
                return new OptionalIntSlot(i);
            }
        }
        return OptionalIntSlot.EMPTY;
    }

    private record OptionalIntSlot(int slot) {
        static final OptionalIntSlot EMPTY = new OptionalIntSlot(-1);

        boolean isEmpty() {
            return slot < 0;
        }
    }
}
