package io.github.imazere.slimefun.api.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class StaticWorldEnvironmentViewTest {
    @Test
    void countsAdjacentWaterIncludingWaterlogged() {
        StaticWorldEnvironmentView env = new StaticWorldEnvironmentView("minecraft:overworld")
                .setCell(1, 64, 0, StaticWorldEnvironmentView.Cell.water())
                .setCell(-1, 64, 0, StaticWorldEnvironmentView.Cell.ofWaterlogged())
                .setCell(0, 64, 1, StaticWorldEnvironmentView.Cell.lava())
                .raining(true);

        assertEquals(2, env.countAdjacentFluid(0, 64, 0, FluidKind.WATER));
        assertEquals(1, env.countAdjacentFluid(0, 64, 0, FluidKind.LAVA));
        assertEquals(3, env.countAdjacentFluid(0, 64, 0, FluidKind.ANY));
        assertTrue(env.isRaining());
    }
}
