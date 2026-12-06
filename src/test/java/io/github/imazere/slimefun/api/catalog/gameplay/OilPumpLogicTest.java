package io.github.imazere.slimefun.api.catalog.gameplay;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.energy.EnergyNode;
import io.github.imazere.slimefun.api.energy.EnergyNodeType;
import io.github.imazere.slimefun.api.geo.ChunkGeoSupplies;
import io.github.imazere.slimefun.api.geo.GeoResource;
import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.machine.MachineLocation;

class OilPumpLogicTest {
    @Test
    void pumpsOilBucketAfterScan() {
        SlimefunApi api = SlimefunApi.createDefault();
        CoreMachineMenus.register(api);
        SlimefunItemId pumpId = SlimefunItemId.parse("slimefun:oil_pump");
        MachineLocation loc = MachineLocation.of("minecraft:overworld", 32, 64, 32);
        BlockMenu menu = api.menus().create(loc, pumpId);
        menu.set(10, LogicalItemStack.ofVanilla("minecraft:bucket", 1));

        ChunkGeoSupplies.ChunkKey chunk = new ChunkGeoSupplies.ChunkKey("minecraft:overworld", 2, 2);
        api.geoSupplies()
                .markScanned(
                        chunk,
                        api.geo(),
                        GeoResource.Dimension.OVERWORLD,
                        Optional.of("minecraft:desert"));

        EnergyNode energy = EnergyNode.create(EnergyNodeType.CONSUMER, 1024L);
        energy.setStored(1024L);
        OilPumpLogic logic = new OilPumpLogic(
                "oil_pump", energy, 14L, api.geoSupplies(), () -> Optional.of(menu), () -> loc);

        for (int i = 0; i < OilPumpLogic.PROCESSING_TIME + 4; i++) {
            logic.tick();
        }
        assertTrue(logic.pumped() >= 1, "pumped=" + logic.pumped() + " progress=" + logic.progress()
                + " needsScan=" + logic.needsScan() + " input=" + menu.get(10) + " out=" + menu.get(14));
        assertTrue(menu.get(14).slimefunId().isPresent());
    }
}
