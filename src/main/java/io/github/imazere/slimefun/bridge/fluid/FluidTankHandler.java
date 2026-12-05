package io.github.imazere.slimefun.bridge.fluid;

import java.util.Objects;
import java.util.Optional;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.TransferPreconditions;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

import io.github.imazere.slimefun.api.fluid.FluidStack;
import io.github.imazere.slimefun.api.fluid.FluidTank;

/**
 * NeoForge {@link ResourceHandler}{@link FluidResource} view over a Slimefun {@link FluidTank}.
 *
 * <p>Amounts are milli-buckets (mB), matching NeoForge fluid units. Transaction rollbacks restore
 * tank content via {@link FluidTank#setContent(FluidStack)}.
 */
public final class FluidTankHandler implements ResourceHandler<FluidResource> {
    private final FluidTank tank;
    private final FluidJournal journal = new FluidJournal();

    public FluidTankHandler(FluidTank tank) {
        this.tank = Objects.requireNonNull(tank, "tank");
    }

    public FluidTank tank() {
        return tank;
    }

    @Override
    public int size() {
        return 1;
    }

    @Override
    public FluidResource getResource(int index) {
        checkIndex(index);
        return tank.storedFluidId().flatMap(FluidTankHandler::toResource).orElse(FluidResource.EMPTY);
    }

    @Override
    public long getAmountAsLong(int index) {
        checkIndex(index);
        return tank.storedMb();
    }

    @Override
    public long getCapacityAsLong(int index, FluidResource resource) {
        checkIndex(index);
        Objects.requireNonNull(resource, "resource");
        if (!resource.isEmpty() && !isValid(index, resource)) {
            return 0L;
        }
        return tank.capacityMb();
    }

    @Override
    public boolean isValid(int index, FluidResource resource) {
        checkIndex(index);
        Objects.requireNonNull(resource, "resource");
        TransferPreconditions.checkNonEmpty(resource);
        return toFluidId(resource).map(tank::accepts).orElse(false);
    }

    @Override
    public int insert(int index, FluidResource resource, int amount, TransactionContext transaction) {
        checkIndex(index);
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        Optional<String> fluidId = toFluidId(resource);
        if (fluidId.isEmpty() || amount == 0) {
            return 0;
        }
        journal.updateSnapshots(transaction);
        long accepted = tank.insert(FluidStack.of(fluidId.get(), amount));
        return (int) Math.min(Integer.MAX_VALUE, accepted);
    }

    @Override
    public int extract(int index, FluidResource resource, int amount, TransactionContext transaction) {
        checkIndex(index);
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        Optional<String> fluidId = toFluidId(resource);
        if (fluidId.isEmpty() || amount == 0) {
            return 0;
        }
        if (tank.storedFluidId().filter(fluidId.get()::equals).isEmpty()) {
            return 0;
        }
        journal.updateSnapshots(transaction);
        FluidStack taken = tank.extract(amount);
        return (int) Math.min(Integer.MAX_VALUE, taken.amountMb());
    }

    public static Optional<FluidResource> toResource(String fluidId) {
        Objects.requireNonNull(fluidId, "fluidId");
        Identifier id;
        try {
            id = Identifier.parse(fluidId);
        } catch (RuntimeException ex) {
            return Optional.empty();
        }
        Fluid fluid = BuiltInRegistries.FLUID.getValue(id);
        if (fluid == Fluids.EMPTY) {
            return Optional.empty();
        }
        return Optional.of(FluidResource.of(fluid));
    }

    public static Optional<String> toFluidId(FluidResource resource) {
        Objects.requireNonNull(resource, "resource");
        if (resource.isEmpty()) {
            return Optional.empty();
        }
        return Optional.ofNullable(BuiltInRegistries.FLUID.getKey(resource.getFluid()))
                .map(Identifier::toString);
    }

    private static void checkIndex(int index) {
        if (index != 0) {
            throw new IndexOutOfBoundsException("FluidTankHandler only has index 0, got " + index);
        }
    }

    private final class FluidJournal extends SnapshotJournal<FluidStack> {
        @Override
        protected FluidStack createSnapshot() {
            return tank.content();
        }

        @Override
        protected void revertToSnapshot(FluidStack snapshot) {
            tank.setContent(snapshot);
        }
    }
}
