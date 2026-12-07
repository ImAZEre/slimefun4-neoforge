package io.github.imazere.slimefun.api.catalog.gameplay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.energy.EnergyNetwork;
import io.github.imazere.slimefun.api.energy.EnergyNode;
import io.github.imazere.slimefun.api.energy.EnergyNodeType;

class EnergyRegulatorLogicTest {
    @Test
    void tickDistributesAcrossLinkedNetwork() {
        EnergyNetwork network = new EnergyNetwork();
        EnergyNode generator = EnergyNode.create(EnergyNodeType.GENERATOR, 500);
        EnergyNode consumer = EnergyNode.create(EnergyNodeType.CONSUMER, 200);
        network.addNode(generator);
        network.addNode(consumer);
        network.connect(generator.id(), consumer.id());
        generator.insert(100);

        EnergyRegulatorLogic regulator = new EnergyRegulatorLogic("energy_regulator", network, 40);
        assertTrue(regulator.tick() > 0);
        assertEquals(40, regulator.distributed());
        assertEquals(40, consumer.stored());
        assertEquals(60, generator.stored());
    }
}
