package io.github.imazere.slimefun.api.energy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class EnergyNetworkTest {
    @Test
    void transferBetweenConnectedNodes() {
        EnergyNetwork network = new EnergyNetwork();
        EnergyNode generator = EnergyNode.create(EnergyNodeType.GENERATOR, 1000);
        EnergyNode consumer = EnergyNode.create(EnergyNodeType.CONSUMER, 500);
        network.addNode(generator);
        network.addNode(consumer);
        network.connect(generator.id(), consumer.id());

        assertEquals(100, generator.insert(100));
        long moved = network.transfer(generator.id(), consumer.id(), 40);

        assertEquals(40, moved);
        assertEquals(60, generator.stored());
        assertEquals(40, consumer.stored());
        assertTrue(network.areConnected(generator.id(), consumer.id()));
    }

    @Test
    void transferFailsWhenNotLinked() {
        EnergyNetwork network = new EnergyNetwork();
        EnergyNode a = EnergyNode.create(EnergyNodeType.CAPACITOR, 100);
        EnergyNode b = EnergyNode.create(EnergyNodeType.CAPACITOR, 100);
        network.addNode(a);
        network.addNode(b);
        a.insert(50);

        assertEquals(0, network.transfer(a.id(), b.id(), 25));
        assertEquals(50, a.stored());
        assertEquals(0, b.stored());
    }

    @Test
    void transferFollowsMultiHopPath() {
        EnergyNetwork network = new EnergyNetwork();
        EnergyNode generator = EnergyNode.create(EnergyNodeType.GENERATOR, 1000);
        EnergyNode capacitor = EnergyNode.create(EnergyNodeType.CAPACITOR, 500);
        EnergyNode consumer = EnergyNode.create(EnergyNodeType.CONSUMER, 500);
        network.addNode(generator);
        network.addNode(capacitor);
        network.addNode(consumer);
        network.connect(generator.id(), capacitor.id());
        network.connect(capacitor.id(), consumer.id());

        assertTrue(network.hasPath(generator.id(), consumer.id()));
        assertTrue(!network.areConnected(generator.id(), consumer.id()));

        assertEquals(80, generator.insert(80));
        // 2 hops → one intermediate hop burns LOSS_PER_HOP; request 50 → deliver 49.
        long moved = network.transfer(generator.id(), consumer.id(), 50);
        assertEquals(50 - EnergyNetwork.LOSS_PER_HOP, moved);
        assertEquals(80 - 50, generator.stored());
        assertEquals(50 - EnergyNetwork.LOSS_PER_HOP, consumer.stored());
    }

    @Test
    void transferAppliesPerHopLoss() {
        EnergyNetwork network = new EnergyNetwork();
        EnergyNode a = EnergyNode.create(EnergyNodeType.GENERATOR, 1000);
        EnergyNode mid = EnergyNode.create(EnergyNodeType.CAPACITOR, 500);
        EnergyNode b = EnergyNode.create(EnergyNodeType.CONSUMER, 500);
        network.addNode(a);
        network.addNode(mid);
        network.addNode(b);
        network.connect(a.id(), mid.id());
        network.connect(mid.id(), b.id());
        a.insert(100);
        long moved = network.transfer(a.id(), b.id(), 20);
        assertEquals(20 - EnergyNetwork.LOSS_PER_HOP, moved);
    }
}
