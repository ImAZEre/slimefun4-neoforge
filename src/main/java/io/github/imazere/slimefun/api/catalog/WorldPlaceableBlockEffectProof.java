package io.github.imazere.slimefun.api.catalog;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.catalog.gameplay.PlaceableBlockBindings;
import io.github.imazere.slimefun.api.event.BlockInteractContext;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.world.StaticWorldEnvironmentView;

/** Verifies placeable-block interactions through {@link PlaceableBlockBindings}. */
public final class WorldPlaceableBlockEffectProof {
    private static final UUID PROOF_PLAYER = UUID.fromString("00000000-0000-0000-0000-0000000000aa");
    private static volatile Set<SlimefunItemId> cached;

    private WorldPlaceableBlockEffectProof() {}

    public static Set<SlimefunItemId> verified(SlimefunApi api) {
        Set<SlimefunItemId> hit = cached;
        if (hit != null) {
            return hit;
        }
        synchronized (WorldPlaceableBlockEffectProof.class) {
            if (cached != null) {
                return cached;
            }
            PlaceableBlockBindings.register(api);
            Set<SlimefunItemId> ids = new HashSet<>();
            verifyElevator(api, ids);
            cached = Set.copyOf(ids);
            return cached;
        }
    }

    public static Set<SlimefunItemId> verifiedElevatorOnly(SlimefunApi api) {
        PlaceableBlockBindings.register(api);
        Set<SlimefunItemId> ids = new HashSet<>();
        verifyElevator(api, ids);
        return ids;
    }

    /** Elevator column move plus spawner / wither-proof interact effects. */
    public static Set<SlimefunItemId> verifiedAuditedPlaceables(SlimefunApi api) {
        PlaceableBlockBindings.register(api);
        Set<SlimefunItemId> ids = new HashSet<>();
        verifyElevator(api, ids);
        verifySpawnerInteract(api, ids, "broken_spawner");
        verifySpawnerInteract(api, ids, "reinforced_spawner");
        verifyWitherProof(api, ids, "wither_proof_glass");
        verifyWitherProof(api, ids, "wither_proof_obsidian");
        verifyWitherProof(api, ids, "hardened_glass");
        return ids;
    }

    private static void verifySpawnerInteract(SlimefunApi api, Set<SlimefunItemId> ids, String path) {
        SlimefunItemId blockId = SlimefunItemId.parse("slimefun:" + path);
        BlockInteractContext ctx = new BlockInteractContext(blockId, PROOF_PLAYER, "proof", 2, 64, 2, true, null);
        if (api.listeners().dispatchBlockInteract(ctx)
                && api.namedStorage()
                        .loadMachineOwner("minecraft:overworld@2,64,2")
                        .filter("spawner-proof"::equals)
                        .isPresent()) {
            ids.add(blockId);
        }
    }

    private static void verifyWitherProof(SlimefunApi api, Set<SlimefunItemId> ids, String path) {
        SlimefunItemId blockId = SlimefunItemId.parse("slimefun:" + path);
        StaticWorldEnvironmentView world = new StaticWorldEnvironmentView("minecraft:overworld");
        PlaceableBlockBindings.columnWorlds().put(PROOF_PLAYER, world);
        try {
            BlockInteractContext ctx = new BlockInteractContext(blockId, PROOF_PLAYER, "proof", 2, 64, 2, true, null);
            if (api.listeners().dispatchBlockInteract(ctx)
                    && PlaceableBlockBindings.witherProofMarked(api, 2, 64, 2)) {
                ids.add(blockId);
            }
        } finally {
            PlaceableBlockBindings.columnWorlds().remove(PROOF_PLAYER);
        }
    }

    private static void verifyElevator(SlimefunApi api, Set<SlimefunItemId> ids) {
        StaticWorldEnvironmentView world = new StaticWorldEnvironmentView("minecraft:overworld");
        world.setBlockId(4, 64, 4, "slimefun:elevator_plate");
        world.setBlockId(4, 72, 4, "slimefun:elevator_plate");
        PlaceableBlockBindings.columnWorlds().put(PROOF_PLAYER, world);
        try {
            SlimefunItemId elevator = SlimefunItemId.parse("slimefun:elevator_plate");
            BlockInteractContext ctx = new BlockInteractContext(elevator, PROOF_PLAYER, "proof", 4, 64, 4, true, null);
            if (api.listeners().dispatchBlockInteract(ctx) && PlaceableBlockBindings.elevatorMoved(PROOF_PLAYER)) {
                ids.add(elevator);
            }
        } finally {
            PlaceableBlockBindings.columnWorlds().remove(PROOF_PLAYER);
        }
    }

    static void clearCacheForTests() {
        cached = null;
        PlaceableBlockBindings.clearProofStateForTests();
    }
}