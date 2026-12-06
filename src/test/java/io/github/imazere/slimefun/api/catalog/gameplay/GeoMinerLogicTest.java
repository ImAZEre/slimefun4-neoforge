package io.github.imazere.slimefun.api.catalog.gameplay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.energy.EnergyNode;
import io.github.imazere.slimefun.api.energy.EnergyNodeType;
import io.github.imazere.slimefun.api.geo.ChunkGeoSupplies;
import io.github.imazere.slimefun.api.geo.GeoResource;
import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.machine.MachineLocation;

class GeoMinerLogicTest {
    @Test
    void minesSaltAfterChunkScan() {
        SlimefunApi api = SlimefunApi.createDefault();
        CoreMachineMenus.register(api);
        SlimefunItemId minerId = SlimefunItemId.parse("slimefun:geo_miner");
        MachineLocation loc = MachineLocation.of("minecraft:overworld", 16, 64, 16);
        BlockMenu menu = api.menus().create(loc, minerId);

        ChunkGeoSupplies.ChunkKey chunk = new ChunkGeoSupplies.ChunkKey("minecraft:overworld", 1, 1);
        api.geoSupplies().markScanned(chunk, api.geo(), GeoResource.Dimension.OVERWORLD);

        EnergyNode energy = EnergyNode.create(EnergyNodeType.CONSUMER, 512L);
        energy.setStored(512L);
        GeoMinerLogic logic = new GeoMinerLogic(
                "geo_miner",
                energy,
                24L,
                1,
                api.geo(),
                api.geoSupplies(),
                () -> Optional.of(menu),
                () -> loc,
                () -> GeoResource.Dimension.OVERWORLD);

        for (int i = 0; i < GeoMinerLogic.PROCESSING_TIME + 2; i++) {
            logic.tick();
        }
        assertTrue(logic.mined() >= 1);
        assertEquals(
                SlimefunItemId.parse("slimefun:salt"),
                menu.get(14).slimefunId().orElseThrow());
    }
}
