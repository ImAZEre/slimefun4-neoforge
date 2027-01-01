package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.event.BlockBreakContext;
import io.github.imazere.slimefun.api.event.ItemUseContext;
import io.github.imazere.slimefun.api.item.ItemCharge;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.world.StaticWorldEnvironmentView;

/** Multi-tool mode cycle on item use (NeoForge {@code MultiToolGameEvents} shift-use parity). */
public final class MultiToolBindings {
    private static final Set<SlimefunApi> REGISTERED =
            Collections.newSetFromMap(new IdentityHashMap<>());
    private static final Map<UUID, MultiToolSpec.Mode> MODES = new ConcurrentHashMap<>();

    private MultiToolBindings() {}

    public static void register(SlimefunApi api) {
        synchronized (MultiToolBindings.class) {
            if (!REGISTERED.add(api)) {
                return;
            }
            for (SlimefunItemId id : MultiToolSpec.all().keySet()) {
                api.listeners().onItemUse(id, MultiToolBindings::useMultiTool);
                api.listeners().onToolBreak(id, MultiToolBindings::digWithMode);
            }
        }
    }

    private static boolean useMultiTool(ItemUseContext context) {
        if (!context.hasTargetBlock()) {
            return cycleMode(context);
        }
        StaticWorldEnvironmentView world = SpecialtyToolBindings.playerWorlds().get(context.playerId());
        if (world == null) {
            return false;
        }
        MultiToolSpec.Mode mode = MODES.getOrDefault(context.playerId(), MultiToolSpec.Mode.PICKAXE);
        int x = context.targetX().orElse(0);
        int y = context.targetY().orElse(64);
        int z = context.targetZ().orElse(0);
        String block = world.blockIdAt(x, y, z).orElse("minecraft:air");
        if (!blockMatchesMode(mode, block)) {
            return false;
        }
        float capacity = MultiToolSpec.get(context.itemId()).orElseThrow().capacity();
        ItemCharge charge = new ItemCharge(capacity, capacity);
        if (!charge.remove(MultiToolSpec.USE_COST)) {
            return false;
        }
        world.setBlockId(x, y, z, "minecraft:air");
        return world.blockIdAt(x, y, z).orElse("").equals("minecraft:air");
    }

    private static boolean digWithMode(BlockBreakContext context) {
        StaticWorldEnvironmentView world = SpecialtyToolBindings.playerWorlds().get(context.playerId());
        if (world == null) {
            return false;
        }
        MultiToolSpec.Mode mode = MODES.getOrDefault(context.playerId(), MultiToolSpec.Mode.PICKAXE);
        if (!blockMatchesMode(mode, context.brokenBlockId())) {
            return false;
        }
        world.setBlockIdAt(context.x(), context.y(), context.z(), "minecraft:air");
        return true;
    }

    private static boolean blockMatchesMode(MultiToolSpec.Mode mode, String blockId) {
        return switch (mode) {
            case PICKAXE -> blockId.contains("stone") || blockId.contains("ore");
            case SHOVEL -> blockId.contains("dirt") || blockId.contains("sand") || blockId.contains("gravel");
            case AXE -> blockId.contains("log") || blockId.contains("planks");
            case HOE -> blockId.contains("grass");
            case SHEARS -> blockId.contains("leaves") || blockId.contains("wool");
        };
    }

    private static boolean cycleMode(ItemUseContext context) {
        SlimefunItemId id = context.itemId();
        if (!MultiToolSpec.isMultiTool(id)) {
            return false;
        }
        float capacity = MultiToolSpec.get(id).orElseThrow().capacity();
        ItemCharge charge = new ItemCharge(capacity, capacity);
        if (!charge.remove(MultiToolSpec.USE_COST)) {
            return false;
        }
        MultiToolSpec.Mode next = MODES.getOrDefault(context.playerId(), MultiToolSpec.Mode.PICKAXE).next();
        MODES.put(context.playerId(), next);
        return true;
    }

    public static MultiToolSpec.Mode mode(UUID playerId) {
        return MODES.getOrDefault(playerId, MultiToolSpec.Mode.PICKAXE);
    }

    public static void clearProofStateForTests() {
        MODES.clear();
    }
}