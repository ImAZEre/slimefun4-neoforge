package io.github.imazere.slimefun.api.fluid;

import java.util.Objects;
import java.util.Optional;

/**
 * Logical portable (item) fluid buffer for bucket-like UX, independent of world tanks.
 *
 * <p>Bridge code maps this onto {@code Capabilities.Fluid.ITEM} / data components.
 */
public final class PortableFluidContents {
    private final long capacityMb;
    private final String acceptedFluidId;
    private String storedFluidId;
    private long storedMb;

    public PortableFluidContents(long capacityMb, String acceptedFluidId) {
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

    public static PortableFluidContents create(long capacityMb) {
        return new PortableFluidContents(capacityMb, null);
    }

    public static PortableFluidContents create(long capacityMb, String acceptedFluidId) {
        return new PortableFluidContents(capacityMb, acceptedFluidId);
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

    public long insert(FluidStack stack) {
        Objects.requireNonNull(stack, "stack");
        if (stack.isEmpty() || !accepts(stack.fluidId())) {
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
                    "container only accepts " + acceptedFluidId + ", got " + stack.fluidId());
        }
        storedFluidId = stack.fluidId();
        storedMb = stack.amountMb();
    }

    /**
     * Moves fluid from this portable container into a world {@link FluidTank}.
     *
     * @return milli-buckets moved
     */
    public long drainInto(FluidTank tank, long amountMb) {
        Objects.requireNonNull(tank, "tank");
        FluidStack extracted = extract(amountMb);
        if (extracted.isEmpty()) {
            return 0;
        }
        long inserted = tank.insert(extracted);
        long leftover = extracted.amountMb() - inserted;
        if (leftover > 0) {
            insert(extracted.withAmount(leftover));
        }
        return inserted;
    }

    /**
     * Fills this portable container from a world {@link FluidTank}.
     *
     * @return milli-buckets moved
     */
    public long fillFrom(FluidTank tank, long amountMb) {
        Objects.requireNonNull(tank, "tank");
        FluidStack extracted = tank.extract(amountMb);
        if (extracted.isEmpty()) {
            return 0;
        }
        long inserted = insert(extracted);
        long leftover = extracted.amountMb() - inserted;
        if (leftover > 0) {
            tank.insert(extracted.withAmount(leftover));
        }
        return inserted;
    }
}
