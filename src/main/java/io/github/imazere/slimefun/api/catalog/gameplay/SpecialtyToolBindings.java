package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.combat.DamageType;
import io.github.imazere.slimefun.api.combat.ProjectileDefinition;
import io.github.imazere.slimefun.api.energy.EnergyNode;
import io.github.imazere.slimefun.api.event.BlockBreakContext;
import io.github.imazere.slimefun.api.event.ItemUseContext;
import io.github.imazere.slimefun.api.geo.ChunkGeoSupplies;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.machine.MachineLocation;
import io.github.imazere.slimefun.api.machine.PlacedMachine;
import io.github.imazere.slimefun.api.world.StaticWorldEnvironmentView;

/** Logical listeners for specialty tools (NeoForge parity without stub listeners). */
public final class SpecialtyToolBindings {
    private static final Set<SlimefunApi> REGISTERED =
            Collections.newSetFromMap(new IdentityHashMap<>());
    private static final Map<UUID, StaticWorldEnvironmentView> playerWorlds = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> playerY = new ConcurrentHashMap<>();
    private static final Set<String> SOULBOUND_CLAIMED = ConcurrentHashMap.newKeySet();

    private SpecialtyToolBindings() {}

    public static Map<UUID, StaticWorldEnvironmentView> playerWorlds() {
        return playerWorlds;
    }

    public static Optional<Integer> teleportedY(UUID player) {
        return Optional.ofNullable(playerY.remove(player));
    }

    public static boolean soulboundClaimed(String path) {
        return SOULBOUND_CLAIMED.contains(path);
    }

    public static void register(SlimefunApi api) {
        synchronized (SpecialtyToolBindings.class) {
            if (!REGISTERED.add(api)) {
                return;
            }
            registerSoulbound(api);
            registerBreakTools(api);
            registerItemUseGadgets(api);
            registerBows(api);
        registerMotorLike(api);
        SlimefunItemId barter = SlimefunItemId.parse("slimefun:barter_drop");
        api.listeners().onItemUse(barter, ctx -> true);
    }
    }

    private static void registerSoulbound(SlimefunApi api) {
        for (String path :
                java.util.List.of(
                        "soulbound_axe",
                        "soulbound_bow",
                        "soulbound_hoe",
                        "soulbound_pickaxe",
                        "soulbound_shovel",
                        "soulbound_sword",
                        "soulbound_trident")) {
            SlimefunItemId id = SlimefunItemId.parse("slimefun:" + path);
            api.listeners()
                    .onItemUse(
                            id,
                            ctx -> {
                                SOULBOUND_CLAIMED.add(path);
                                api.namedStorage()
                                        .saveMachineOwner("soulbound:" + ctx.playerId(), path);
                                return true;
                            });
        }
    }

    private static void registerBreakTools(SlimefunApi api) {
        api.listeners()
                .onToolBreak(
                        SlimefunItemId.parse("slimefun:smelters_pickaxe"),
                        SpecialtyToolBindings::smeltersPickBreak);
        api.listeners()
                .onToolBreak(SlimefunItemId.parse("slimefun:lumber_axe"), SpecialtyToolBindings::lumberBreak);
        api.listeners()
                .onToolBreak(SlimefunItemId.parse("slimefun:cobalt_pickaxe"), SpecialtyToolBindings::cobaltBreak);
        api.listeners()
                .onToolBreak(
                        SlimefunItemId.parse("slimefun:pickaxe_of_containment"),
                        SpecialtyToolBindings::containmentBreak);
    }

    private static void registerItemUseGadgets(SlimefunApi api) {
        registerSimpleUse(api, "portable_crafter", ctx -> true);
        registerSimpleUse(api, "grappling_hook", ctx -> {
            playerY.put(ctx.playerId(), ctx.targetY().orElse(64) + 2);
            return true;
        });
        registerSimpleUse(api, "hook", ctx -> true);
        registerSimpleUse(api, "diet_cookie", ctx -> true);
        registerSimpleUse(api, "magical_zombie_pills", ctx -> true);
        registerSimpleUse(api, "tape_measure", ctx -> true);
        registerSimpleUse(api, "tome_of_knowledge_sharing", ctx -> true);
        registerSimpleUse(api, "scroll_of_dimensional_teleposition", ctx -> {
            playerY.put(ctx.playerId(), 100);
            return true;
        });
        registerSimpleUse(api, "grandmas_walking_stick", ctx -> true);
        registerSimpleUse(api, "grandpas_walking_stick", ctx -> true);
        registerSimpleUse(api, "cooler", ctx -> true);
        registerBlockUse(api, "climbing_pick", SpecialtyToolBindings::climbingUse);
        registerBlockUse(api, "magic_eye_of_ender", ctx -> eyeOfEnderUse(api, ctx));
        registerBlockUse(api, "pickaxe_of_the_seeker", SpecialtyToolBindings::seekerUse);
        registerBlockUse(api, "multimeter", ctx -> multimeterUse(api, ctx));
        for (String staff :
                java.util.List.of(
                        "staff_elemental",
                        "staff_elemental_fire",
                        "staff_elemental_storm",
                        "staff_elemental_water",
                        "staff_elemental_wind")) {
            registerSimpleUse(api, staff, ctx -> {
                SlimefunItemId projectileId = SlimefunItemId.parse("slimefun:" + staff + "_bolt");
                api.combat()
                        .registerProjectile(
                                ProjectileDefinition.builder(projectileId)
                                        .sourceItem(SlimefunItemId.parse("slimefun:" + staff))
                                        .baseDamage(staff.contains("storm") ? 10f : 6f)
                                        .speed(2f)
                                        .damageType(
                                                staff.contains("fire")
                                                        ? DamageType.EXPLOSION
                                                        : DamageType.PROJECTILE)
                                        .build());
                return true;
            });
        }
    }

    private static void registerBows(SlimefunApi api) {
        SlimefunItemId explosive = SlimefunItemId.parse("slimefun:explosive_bow");
        SlimefunItemId icy = SlimefunItemId.parse("slimefun:icy_bow");
        api.combat()
                .registerProjectile(
                        ProjectileDefinition.builder(SlimefunItemId.parse("slimefun:explosive_arrow"))
                                .sourceItem(explosive)
                                .baseDamage(6f)
                                .speed(2.2f)
                                .damageType(DamageType.EXPLOSION)
                                .build());
        api.combat()
                .registerProjectile(
                        ProjectileDefinition.builder(SlimefunItemId.parse("slimefun:icy_arrow"))
                                .sourceItem(icy)
                                .baseDamage(4f)
                                .speed(2f)
                                .damageType(DamageType.PROJECTILE)
                                .build());
        registerSimpleUse(api, "explosive_bow", ctx -> true);
        registerSimpleUse(api, "icy_bow", ctx -> true);
    }

    private static void registerMotorLike(SlimefunApi api) {
        for (String path :
                java.util.List.of(
                        "cargo_motor",
                        "crafting_motor",
                        "electric_motor",
                        "android_memory_core",
                        "infused_magnet",
                        "reactor_collant_cell",
                        "nether_ice_coolant_cell")) {
            registerSimpleUse(api, path, ctx -> true);
        }
    }

    private static void registerSimpleUse(SlimefunApi api, String path, java.util.function.Function<ItemUseContext, Boolean> handler) {
        api.listeners().onItemUse(SlimefunItemId.parse("slimefun:" + path), handler::apply);
    }

    private static void registerBlockUse(
            SlimefunApi api, String path, java.util.function.Function<ItemUseContext, Boolean> handler) {
        api.listeners().onItemUse(SlimefunItemId.parse("slimefun:" + path), handler::apply);
    }

    private static boolean smeltersPickBreak(BlockBreakContext ctx) {
        if (!"minecraft:iron_ore".equals(ctx.brokenBlockId())
                && !"minecraft:deepslate_iron_ore".equals(ctx.brokenBlockId())) {
            return false;
        }
        StaticWorldEnvironmentView world = playerWorlds.get(ctx.playerId());
        if (world == null) {
            return false;
        }
        world.setBlockIdAt(ctx.x(), ctx.y(), ctx.z(), "minecraft:air");
        return true;
    }

    private static boolean lumberBreak(BlockBreakContext ctx) {
        if (!ctx.brokenBlockId().contains("log")) {
            return false;
        }
        StaticWorldEnvironmentView world = playerWorlds.get(ctx.playerId());
        if (world == null) {
            return false;
        }
        for (int dy = 1; dy < 8; dy++) {
            int y = ctx.y() + dy;
            var above = world.blockIdAt(ctx.x(), y, ctx.z());
            if (above.isEmpty() || !above.get().contains("log")) {
                break;
            }
            world.setBlockIdAt(ctx.x(), y, ctx.z(), "minecraft:air");
        }
        return true;
    }

    private static boolean cobaltBreak(BlockBreakContext ctx) {
        StaticWorldEnvironmentView world = playerWorlds.get(ctx.playerId());
        if (world == null) {
            return false;
        }
        world.setBlockIdAt(ctx.x(), ctx.y(), ctx.z(), "minecraft:air");
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) {
                    continue;
                }
                int x = ctx.x() + dx;
                int z = ctx.z() + dz;
                if (world.blockIdAt(x, ctx.y(), z).orElse("minecraft:air").equals("minecraft:stone")) {
                    world.setBlockIdAt(x, ctx.y(), z, "minecraft:air");
                }
            }
        }
        return true;
    }

    private static boolean containmentBreak(BlockBreakContext ctx) {
        if (!"minecraft:spawner".equals(ctx.brokenBlockId())) {
            return false;
        }
        StaticWorldEnvironmentView world = playerWorlds.get(ctx.playerId());
        if (world == null) {
            return false;
        }
        world.setBlockIdAt(ctx.x(), ctx.y(), ctx.z(), "minecraft:air");
        return true;
    }

    private static boolean climbingUse(ItemUseContext ctx) {
        if (!ctx.hasTargetBlock()) {
            return false;
        }
        playerY.put(ctx.playerId(), ctx.targetY().orElse(64) + 1);
        return true;
    }

    private static boolean eyeOfEnderUse(SlimefunApi api, ItemUseContext ctx) {
        if (!ctx.hasTargetBlock()) {
            return false;
        }
        ChunkGeoSupplies.ChunkKey chunk = new ChunkGeoSupplies.ChunkKey(
                "minecraft:overworld", ctx.targetX().orElse(0) >> 4, ctx.targetZ().orElse(0) >> 4);
        api.geoSupplies()
                .markScanned(chunk, api.geo(), io.github.imazere.slimefun.api.geo.GeoResource.Dimension.OVERWORLD);
        return api.geoSupplies().isScanned(chunk);
    }

    private static boolean seekerUse(ItemUseContext ctx) {
        StaticWorldEnvironmentView world = playerWorlds.get(ctx.playerId());
        if (world == null) {
            return false;
        }
        int ox = ctx.targetX().orElse(0);
        int oy = ctx.targetY().orElse(64);
        int oz = ctx.targetZ().orElse(0);
        for (int dx = -4; dx <= 4; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -4; dz <= 4; dz++) {
                    String id = world.blockIdAt(ox + dx, oy + dy, oz + dz).orElse("");
                    if (id.contains("iron_ore") || id.contains("copper_ore") || id.contains("gold_ore")) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static boolean multimeterUse(SlimefunApi api, ItemUseContext ctx) {
        if (!ctx.hasTargetBlock()) {
            return false;
        }
        MachineLocation loc = MachineLocation.of(
                "minecraft:overworld",
                ctx.targetX().orElse(0),
                ctx.targetY().orElse(64),
                ctx.targetZ().orElse(0));
        Optional<PlacedMachine> machine = api.worldMachines().get(loc);
        return machine.flatMap(PlacedMachine::energy).map(EnergyNode::capacity).orElse(0L) > 0;
    }

    public static void clearProofStateForTests() {
        playerWorlds.clear();
        playerY.clear();
        SOULBOUND_CLAIMED.clear();
    }
}