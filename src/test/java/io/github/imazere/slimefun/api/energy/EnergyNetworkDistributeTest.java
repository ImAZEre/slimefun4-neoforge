package io.github.imazere.slimefun.api.energy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class EnergyNetworkDistributeTest {
    @Test
    void distributePushesGeneratorIntoReachableConsumer() {
        EnergyNetwork network = new EnergyNetwork();
        EnergyNode generator = EnergyNode.create(EnergyNodeType.GENERATOR, 1000);
        EnergyNode connector = EnergyNode.create(EnergyNodeType.CONNECTOR, 0);
        EnergyNode consumer = EnergyNode.create(EnergyNodeType.CONSUMER, 500);
        network.addNode(generator);
        network.addNode(connector);
        network.addNode(consumer);
        network.connect(generator.id(), connector.id());
        network.connect(connector.id(), consumer.id());

        generator.insert(80);
        long moved = network.distribute(50);
        assertEquals(50 - EnergyNetwork.LOSS_PER_HOP, moved);
        assertEquals(80 - 50, generator.stored());
        assertEquals(50 - EnergyNetwork.LOSS_PER_HOP, consumer.stored());
    }

    @Test
    void distributeSkipsUnreachableConsumers() {
        EnergyNetwork network = new EnergyNetwork();
        EnergyNode generator = EnergyNode.create(EnergyNodeType.GENERATOR, 100);
        EnergyNode linked = EnergyNode.create(EnergyNodeType.CONSUMER, 100);
        EnergyNode island = EnergyNode.create(EnergyNodeType.CONSUMER, 100);
        network.addNode(generator);
        network.addNode(linked);
        network.addNode(island);
        network.connect(generator.id(), linked.id());
        generator.insert(40);

        long moved = network.distribute(40);
        assertEquals(40, moved);
        assertEquals(40, linked.stored());
        assertEquals(0, island.stored());
    }

    @Test
    void distributeRoundRobinsAcrossConsumers() {
        EnergyNetwork network = new EnergyNetwork();
        EnergyNode capacitor = EnergyNode.create(EnergyNodeType.CAPACITOR, 1000);
        EnergyNode a = EnergyNode.create(EnergyNodeType.CONSUMER, 100);
        EnergyNode b = EnergyNode.create(EnergyNodeType.CONSUMER, 100);
        network.addNode(capacitor);
        network.addNode(a);
        network.addNode(b);
        network.connect(capacitor.id(), a.id());
        network.connect(capacitor.id(), b.id());
        capacitor.insert(60);

        assertTrue(network.distribute(20) > 0);
        assertTrue(network.distribute(20) > 0);
        assertTrue(a.stored() > 0);
        assertTrue(b.stored() > 0);
        assertEquals(60, a.stored() + b.stored() + capacitor.stored());
    }
}
