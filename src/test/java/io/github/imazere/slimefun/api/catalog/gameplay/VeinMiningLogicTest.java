package io.github.imazere.slimefun.api.catalog.gameplay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import net.minecraft.core.BlockPos;

class VeinMiningLogicTest {
    @Test
    void collectsConnectedMatchesUpToCap() {
        Set<BlockPos> ore = new HashSet<>();
        BlockPos origin = new BlockPos(0, 64, 0);
        ore.add(origin);
        ore.add(origin.east());
        ore.add(origin.above());
        ore.add(origin.east().above().north());

        List<BlockPos> vein = VeinMiningLogic.collectVein(origin, ore::contains, 3, 8);
        assertEquals(3, vein.size());
        assertTrue(vein.contains(origin));
    }
}