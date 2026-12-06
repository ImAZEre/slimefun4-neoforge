package io.github.imazere.slimefun.api.fluid;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * A fluid storage node (tank / pipe buffer) measured in milli-buckets.
 *
 * <p>When empty, any fluid may be inserted unless {@link #acceptedFluidId()} is set. When
 * non-empty, only the stored fluid (and the accepted filter, if any) may be inserted.
 */
public final class FluidTank {
    private final UUID id;
    private final long capacityMb;
    private final String acceptedFluidId;
    private String storedFluidId;
    private long storedMb;

    public FluidTank(UUID id, long capacityMb, String acceptedFluidId) {
        this.id = Objects.requireNonNull(id, "id");
        if (capacityMb < 0) {
            throw new IllegalArgumentException("capacityMb must be >= 0");
        }
        this.capacityMb = capacityMb;
        this.acceptedFluidId =
                acceptedFluidId == null || acceptedFluidId.isBlank()
                        ? null
                        : acceptedFluidId.trim();
        this.storedFluidId = null;
        this.storedMb = 0;
    }

    public static FluidTank create(long capacityMb) {
        return new FluidTank(UUID.randomUUID(), capacityMb, null);
    }

    public static FluidTank create(long capacityMb, String acceptedFluidId) {
        return new FluidTank(UUID.randomUUID(), capacityMb, acceptedFluidId);
    }

    public UUID id() {
        return id;
    }

    public long capacityMb() {
        return capacityMb;
    }

    public Optional<String> acceptedFluidId() {
        return Optional.ofNullable(acceptedFluidId);
    }

    public long storedMb() {
        return storedMb;
    }

    public long freeCapacityMb() {
        return capacityMb - storedMb;
    }

    public Optional<String> storedFluidId() {
        return Optional.ofNullable(storedFluidId);
    }

    public FluidStack content() {
        if (storedMb == 0 || storedFluidId == null) {
            return FluidStack.EMPTY;
        }
        return FluidStack.of(storedFluidId, storedMb);
    }

    /** Fill ratio in {@code [0, 1]}. Empty or zero-capacity tanks report {@code 0}. */
    public double fillRatio() {
        if (capacityMb == 0 || storedMb == 0) {
            return 0.0;
        }
        return (double) storedMb / (double) capacityMb;
    }

    /**
     * Relative hydrostatic / head pressure in {@code [0, 1]} from fill ratio. Addons may scale this
     * by pipe tier; empty tanks exert no pressure.
     */
    public double pressure() {
        return fillRatio();
    }

    public boolean accepts(String fluidId) {
        Objects.requireNonNull(fluidId, "fluidId");
        String trimmed = fluidId.trim();
        if (trimmed.isEmpty()) {
            return false;
        }
        if (acceptedFluidId != null && !acceptedFluidId.equals(trimmed)) {
            return false;
        }
        return storedFluidId == null || storedFluidId.equals(trimmed);
    }

    /**
     * Inserts as much of {@code stack} as fits. Returns the amount actually inserted.
     */
    public long insert(FluidStack stack) {
        Objects.requireNonNull(stack, "stack");
        if (stack.isEmpty()) {
            return 0;
        }
        if (!accepts(stack.fluidId())) {
            return 0;
        }
        long accepted = Math.min(stack.amountMb(), freeCapacityMb());
        if (accepted == 0) {
            return 0;
        }
        if (storedFluidId == null) {
            storedFluidId = stack.fluidId();
        }
        storedMb += accepted;
        return accepted;
    }

    /**
     * Extracts up to {@code amountMb} of the stored fluid. Returns the extracted stack (may be
     * empty).
     */
    public FluidStack extract(long amountMb) {
        if (amountMb < 0) {
            throw new IllegalArgumentException("amountMb must be >= 0");
        }
        if (amountMb == 0 || storedMb == 0 || storedFluidId == null) {
            return FluidStack.EMPTY;
        }
        long taken = Math.min(amountMb, storedMb);
        FluidStack out = FluidStack.of(storedFluidId, taken);
        storedMb -= taken;
        if (storedMb == 0) {
            storedFluidId = null;
        }
        return out;
    }

    /**
     * Overwrites stored content. Used by persistence and transfer rollbacks.
     */
    public void setContent(FluidStack stack) {
        Objects.requireNonNull(stack, "stack");
        if (stack.isEmpty()) {
            storedFluidId = null;
            storedMb = 0;
            return;
        }
        if (stack.amountMb() > capacityMb) {
            throw new IllegalArgumentException(
                    "amount exceeds capacity (" + capacityMb + "): " + stack.amountMb());
        }
        if (acceptedFluidId != null && !acceptedFluidId.equals(stack.fluidId())) {
            throw new IllegalArgumentException(
                    "tank only accepts " + acceptedFluidId + ", got " + stack.fluidId());
        }
        storedFluidId = stack.fluidId();
        storedMb = stack.amountMb();
    }
}
