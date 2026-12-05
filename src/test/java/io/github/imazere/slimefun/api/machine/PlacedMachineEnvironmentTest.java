package io.github.imazere.slimefun.api.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.energy.EnergyNetwork;
import io.github.imazere.slimefun.api.energy.EnergyNodeType;
import io.github.imazere.slimefun.api.fluid.FluidNetwork;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.network.NetworkChannelType;
import io.github.imazere.slimefun.api.network.StorageNetworkRegistry;
import io.github.imazere.slimefun.api.network.WirelessEndpoint;
import io.github.imazere.slimefun.api.network.WirelessNetwork;
import io.github.imazere.slimefun.api.tick.MachineTickScheduler;
import io.github.imazere.slimefun.api.world.FluidKind;
import io.github.imazere.slimefun.api.world.StaticWorldEnvironmentView;

class PlacedMachineEnvironmentTest {
    @Test
    void placeInjectsEnvironmentAndPlacementBindings() {
        EnergyNetwork energy = new EnergyNetwork();
        MachineTickScheduler ticker = new MachineTickScheduler();
        FluidNetwork fluids = new FluidNetwork();
        StorageNetworkRegistry storage = new StorageNetworkRegistry();
        WirelessNetwork wireless = new WirelessNetwork();
        var channel = wireless.createChannel("mill-link", NetworkChannelType.ENERGY);
        WorldMachineTracker tracker =
                new WorldMachineTracker(energy, ticker, fluids, storage, wireless);

        StaticWorldEnvironmentView env = new StaticWorldEnvironmentView("minecraft:overworld")
                .setCell(1, 64, 0, StaticWorldEnvironmentView.Cell.water())
                .raining(true);

        MachineDefinition definition = MachineDefinition.builder(SlimefunItemId.parse("slimefun:mill"))
                .energy(EnergyNodeType.GENERATOR, 100)
                .fluidTank(1_000L, "minecraft:water")
                .storage(500)
                .wireless(NetworkChannelType.ENERGY, WirelessEndpoint.Role.BIDIRECTIONAL)
                .logic(ctx -> () -> {
                    assertTrue(ctx.environment().isPresent());
                    assertEquals(1, ctx.requireEnvironment().countAdjacentFluid(0, 64, 0, FluidKind.WATER));
                    assertTrue(ctx.requireEnvironment().isRaining());
                    ctx.requireFluidTank().insert(io.github.imazere.slimefun.api.fluid.FluidStack.water(10));
                    ctx.requireStorage().insert(
                            io.github.imazere.slimefun.api.inventory.LogicalItemStack.ofVanilla(
                                    "minecraft:cobblestone", 1));
                    ctx.requireEnergy().insert(5);
                    return 1;
                })
                .build();

        MachineLocation location = MachineLocation.of("minecraft:overworld", 0, 64, 0);
        PlacementExtras extras = PlacementExtras.EMPTY.withWireless(
                java.util.UUID.fromString("aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee"), channel.id());
        PlacedMachine placed =
                tracker.place(definition, location, null, 0L, env, extras);

        assertTrue(placed.environment().isPresent());
        assertTrue(placed.fluidTank().isPresent());
        assertTrue(placed.storage().isPresent());
        assertTrue(placed.wireless().isPresent());
        assertEquals(channel.id(), placed.wireless().orElseThrow().channelId().orElseThrow());

        assertEquals(1, ticker.runTick());
        assertEquals(10, placed.fluidTank().orElseThrow().storedMb());
        assertEquals(1, placed.storage().orElseThrow().stored());
        assertEquals(5, placed.energy().orElseThrow().stored());
    }
}
