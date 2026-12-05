package io.github.imazere.slimefun.bridge.energy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import net.neoforged.neoforge.transfer.transaction.Transaction;

import io.github.imazere.slimefun.api.energy.EnergyNetwork;
import io.github.imazere.slimefun.api.energy.EnergyNode;
import io.github.imazere.slimefun.api.energy.EnergyNodeType;

class EnergyNetworkFeBridgeTest {
    @Test
    void wrapExposesFeHandlerOverNetworkNode() {
        EnergyNetwork network = new EnergyNetwork();
        EnergyNetworkFeBridge bridge = new EnergyNetworkFeBridge(network);
        EnergyNode node = EnergyNode.create(EnergyNodeType.CAPACITOR, 500);

        EnergyNodeHandler handler = bridge.addAndWrap(node);
        assertEquals(0, handler.getAmountAsInt());
        assertEquals(500, handler.getCapacityAsInt());

        try (Transaction tx = Transaction.openRoot()) {
            assertEquals(120, handler.insert(120, tx));
            tx.commit();
        }

        assertEquals(120, node.stored());
        assertEquals(120, handler.getAmountAsInt());
        assertTrue(bridge.getHandler(node.id()).isPresent());
    }

    @Test
    void transactionRollbackRestoresNode() {
        EnergyNetwork network = new EnergyNetwork();
        EnergyNetworkFeBridge bridge = new EnergyNetworkFeBridge(network);
        EnergyNode node = EnergyNode.create(EnergyNodeType.GENERATOR, 200);
        node.setStored(50);
        EnergyNodeHandler handler = bridge.addAndWrap(node);

        try (Transaction tx = Transaction.openRoot()) {
            handler.insert(30, tx);
            assertEquals(80, node.stored());
            // no commit — abort on close
        }

        assertEquals(50, node.stored());
    }

    @Test
    void networkTransferStillWorksAlongsideFeView() {
        EnergyNetwork network = new EnergyNetwork();
        EnergyNetworkFeBridge bridge = new EnergyNetworkFeBridge(network);
        EnergyNode generator = EnergyNode.create(EnergyNodeType.GENERATOR, 1000);
        EnergyNode consumer = EnergyNode.create(EnergyNodeType.CONSUMER, 500);
        bridge.addAndWrap(generator);
        bridge.addAndWrap(consumer);
        network.connect(generator.id(), consumer.id());

        generator.insert(100);
        assertEquals(40, network.transfer(generator.id(), consumer.id(), 40));
        assertEquals(60, bridge.wrapExisting(generator.id()).getAmountAsInt());
        assertEquals(40, bridge.wrapExisting(consumer.id()).getAmountAsInt());
    }
}
