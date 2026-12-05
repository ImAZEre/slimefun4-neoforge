package io.github.imazere.slimefun.api.machine;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import io.github.imazere.slimefun.api.fluid.FluidStack;

/**
 * Persisted / restored per-placement bindings beyond energy (fluid tank, MSS pool, wireless
 * endpoint).
 */
public final class PlacementExtras {
    public static final PlacementExtras EMPTY = new PlacementExtras(null, null, 0L, null, null, null);

    private final UUID fluidTankId;
    private final String fluidId;
    private final long fluidStoredMb;
    private final UUID storageId;
    private final UUID wirelessId;
    private final UUID wirelessChannelId;

    public PlacementExtras(
            UUID fluidTankId,
            String fluidId,
            long fluidStoredMb,
            UUID storageId,
            UUID wirelessId,
            UUID wirelessChannelId) {
        this.fluidTankId = fluidTankId;
        this.fluidId = fluidId;
        if (fluidStoredMb < 0) {
            throw new IllegalArgumentException("fluidStoredMb must be >= 0");
        }
        this.fluidStoredMb = fluidStoredMb;
        this.storageId = storageId;
        this.wirelessId = wirelessId;
        this.wirelessChannelId = wirelessChannelId;
    }

    public static PlacementExtras ofFluid(UUID tankId, FluidStack content) {
        Objects.requireNonNull(tankId, "tankId");
        Objects.requireNonNull(content, "content");
        if (content.isEmpty()) {
            return new PlacementExtras(tankId, null, 0L, null, null, null);
        }
        return new PlacementExtras(tankId, content.fluidId(), content.amountMb(), null, null, null);
    }

    public Optional<UUID> fluidTankId() {
        return Optional.ofNullable(fluidTankId);
    }

    public Optional<String> fluidId() {
        return Optional.ofNullable(fluidId);
    }

    public long fluidStoredMb() {
        return fluidStoredMb;
    }

    public FluidStack fluidContent() {
        if (fluidStoredMb == 0 || fluidId == null) {
            return FluidStack.EMPTY;
        }
        return FluidStack.of(fluidId, fluidStoredMb);
    }

    public Optional<UUID> storageId() {
        return Optional.ofNullable(storageId);
    }

    public Optional<UUID> wirelessId() {
        return Optional.ofNullable(wirelessId);
    }

    public Optional<UUID> wirelessChannelId() {
        return Optional.ofNullable(wirelessChannelId);
    }

    public PlacementExtras withFluid(UUID tankId, FluidStack content) {
        Objects.requireNonNull(tankId, "tankId");
        Objects.requireNonNull(content, "content");
        if (content.isEmpty()) {
            return new PlacementExtras(tankId, null, 0L, storageId, wirelessId, wirelessChannelId);
        }
        return new PlacementExtras(
                tankId, content.fluidId(), content.amountMb(), storageId, wirelessId, wirelessChannelId);
    }

    public PlacementExtras withStorage(UUID storageId) {
        return new PlacementExtras(
                fluidTankId, fluidId, fluidStoredMb, storageId, wirelessId, wirelessChannelId);
    }

    public PlacementExtras withWireless(UUID wirelessId, UUID channelId) {
        return new PlacementExtras(
                fluidTankId, fluidId, fluidStoredMb, storageId, wirelessId, channelId);
    }
}
