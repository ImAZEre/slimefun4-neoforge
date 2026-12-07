package io.github.imazere.slimefun.api.android;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

class AndroidFuelCatalogTest {
    @Test
    void solidFuelsMatchUpstreamTicks() {
        assertEquals(
                8,
                AndroidFuelCatalog.ticksFor(
                                AndroidFuelSource.SOLID, LogicalItemStack.ofVanilla("minecraft:coal", 1))
                        .orElse(-1));
        assertEquals(
                80,
                AndroidFuelCatalog.ticksFor(
                                AndroidFuelSource.SOLID,
                                LogicalItemStack.ofVanilla("minecraft:coal_block", 1))
                        .orElse(-1));
        assertEquals(
                2,
                AndroidFuelCatalog.ticksFor(
                                AndroidFuelSource.SOLID,
                                LogicalItemStack.ofVanilla("minecraft:oak_log", 1))
                        .orElse(-1));
    }

    @Test
    void liquidAndNuclearFuels() {
        assertEquals(
                500,
                AndroidFuelCatalog.ticksFor(
                                AndroidFuelSource.LIQUID,
                                LogicalItemStack.ofSlimefun(
                                        SlimefunItemId.parse("slimefun:bucket_of_fuel"), 1))
                        .orElse(-1));
        assertEquals(
                2500,
                AndroidFuelCatalog.ticksFor(
                                AndroidFuelSource.NUCLEAR,
                                LogicalItemStack.ofSlimefun(SlimefunItemId.parse("slimefun:uranium"), 1))
                        .orElse(-1));
        assertTrue(AndroidFuelCatalog.ticksFor(
                        AndroidFuelSource.SOLID,
                        LogicalItemStack.ofSlimefun(SlimefunItemId.parse("slimefun:uranium"), 1))
                .isEmpty());
    }

    @Test
    void fuelSourceFollowsTier() {
        assertEquals(AndroidFuelSource.SOLID, AndroidFuelSource.forTier(1));
        assertEquals(AndroidFuelSource.LIQUID, AndroidFuelSource.forTier(2));
        assertEquals(AndroidFuelSource.NUCLEAR, AndroidFuelSource.forTier(3));
    }
}
