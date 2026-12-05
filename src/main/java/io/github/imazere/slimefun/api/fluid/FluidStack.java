package io.github.imazere.slimefun.api.fluid;

import java.util.Objects;

/**
 * Amount of a named fluid in milli-buckets (mB), matching common NeoForge fluid units.
 */
public final class FluidStack {
    public static final FluidStack EMPTY = new FluidStack(null, 0);

    private final String fluidId;
    private final long amountMb;

    private FluidStack(String fluidId, long amountMb) {
        this.fluidId = fluidId;
        this.amountMb = amountMb;
        if (amountMb < 0) {
            throw new IllegalArgumentException("amountMb must be >= 0");
        }
        if (amountMb == 0 && fluidId != null) {
            throw new IllegalArgumentException("empty stack must not name a fluid");
        }
        if (amountMb > 0 && (fluidId == null || fluidId.isBlank())) {
            throw new IllegalArgumentException("non-empty stack requires fluidId");
        }
    }

    public static FluidStack of(String fluidId, long amountMb) {
        Objects.requireNonNull(fluidId, "fluidId");
        String trimmed = fluidId.trim();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException("fluidId must not be blank");
        }
        if (amountMb <= 0) {
            return EMPTY;
        }
        return new FluidStack(trimmed, amountMb);
    }

    public static FluidStack water(long amountMb) {
        return of("minecraft:water", amountMb);
    }

    public static FluidStack lava(long amountMb) {
        return of("minecraft:lava", amountMb);
    }

    public boolean isEmpty() {
        return amountMb == 0;
    }

    public String fluidId() {
        if (isEmpty()) {
            throw new IllegalStateException("EMPTY has no fluidId");
        }
        return fluidId;
    }

    public long amountMb() {
        return amountMb;
    }

    public FluidStack withAmount(long newAmountMb) {
        if (newAmountMb <= 0) {
            return EMPTY;
        }
        if (isEmpty()) {
            throw new IllegalStateException("cannot set amount on EMPTY");
        }
        return new FluidStack(fluidId, newAmountMb);
    }

    public boolean sameFluid(FluidStack other) {
        Objects.requireNonNull(other, "other");
        if (isEmpty() && other.isEmpty()) {
            return true;
        }
        if (isEmpty() || other.isEmpty()) {
            return false;
        }
        return fluidId.equals(other.fluidId);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof FluidStack other)) {
            return false;
        }
        return amountMb == other.amountMb && Objects.equals(fluidId, other.fluidId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(fluidId, amountMb);
    }

    @Override
    public String toString() {
        if (isEmpty()) {
            return "FluidStack[EMPTY]";
        }
        return "FluidStack[" + fluidId + " " + amountMb + "mB]";
    }
}
