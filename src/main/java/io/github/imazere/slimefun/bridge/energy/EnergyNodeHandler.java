package io.github.imazere.slimefun.bridge.energy;

import java.util.Objects;

import net.neoforged.neoforge.transfer.TransferPreconditions;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

import io.github.imazere.slimefun.api.energy.EnergyNode;

/**
 * NeoForge {@link EnergyHandler} view over a Slimefun {@link EnergyNode}.
 *
 * <p>Uses {@link EnergyConversion} for SF ↔ FE. Transaction rollbacks restore the node's stored SF
 * energy via {@link EnergyNode#setStored(long)}.
 */
public final class EnergyNodeHandler implements EnergyHandler {
    private final EnergyNode node;
    private final EnergyConversion conversion;
    private final EnergyJournal journal = new EnergyJournal();

    public EnergyNodeHandler(EnergyNode node, EnergyConversion conversion) {
        this.node = Objects.requireNonNull(node, "node");
        this.conversion = Objects.requireNonNull(conversion, "conversion");
    }

    public EnergyNodeHandler(EnergyNode node) {
        this(node, EnergyConversion.defaults());
    }

    public EnergyNode node() {
        return node;
    }

    public EnergyConversion conversion() {
        return conversion;
    }

    @Override
    public long getAmountAsLong() {
        return conversion.toFe(node.stored());
    }

    @Override
    public long getCapacityAsLong() {
        return conversion.toFe(node.capacity());
    }

    @Override
    public int insert(int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonNegative(amount);
        if (amount == 0) {
            return 0;
        }
        long sfAmount = conversion.toSf(amount);
        if (sfAmount == 0) {
            return 0;
        }
        journal.updateSnapshots(transaction);
        long acceptedSf = node.insert(sfAmount);
        return conversion.toFe(acceptedSf);
    }

    @Override
    public int extract(int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonNegative(amount);
        if (amount == 0) {
            return 0;
        }
        long sfAmount = conversion.toSf(amount);
        if (sfAmount == 0) {
            return 0;
        }
        journal.updateSnapshots(transaction);
        long takenSf = node.extract(sfAmount);
        return conversion.toFe(takenSf);
    }

    private final class EnergyJournal extends SnapshotJournal<Long> {
        @Override
        protected Long createSnapshot() {
            return node.stored();
        }

        @Override
        protected void revertToSnapshot(Long snapshot) {
            node.setStored(snapshot);
        }
    }
}
