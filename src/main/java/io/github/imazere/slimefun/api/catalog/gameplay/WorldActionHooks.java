package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.function.Function;

import io.github.imazere.slimefun.api.android.AndroidWorldActor;
import io.github.imazere.slimefun.api.machine.PlacedMachineContext;

/**
 * Installable world-side hooks so logical machine factories stay free of NeoForge types.
 *
 * <p>Bridges call {@link #installBlockPlacer} / {@link #installIndustrialMiner} during mod init.
 */
public final class WorldActionHooks {
    private static volatile BlockPlacerLogic.PlaceActor blockPlacer = (origin, stack) -> false;
    private static volatile Function<PlacedMachineContext, AndroidWorldActor> industrialMiner =
            ctx -> AndroidWorldActor.noop();

    private WorldActionHooks() {}

    public static void installBlockPlacer(BlockPlacerLogic.PlaceActor actor) {
        blockPlacer = actor == null ? (origin, stack) -> false : actor;
    }

    public static void installIndustrialMiner(Function<PlacedMachineContext, AndroidWorldActor> factory) {
        industrialMiner = factory == null ? ctx -> AndroidWorldActor.noop() : factory;
    }

    public static BlockPlacerLogic.PlaceActor blockPlacer() {
        return blockPlacer;
    }

    public static AndroidWorldActor industrialMiner(PlacedMachineContext ctx) {
        return industrialMiner.apply(ctx);
    }
}
