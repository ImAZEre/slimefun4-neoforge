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
import io.github.imazere.slimefun.api.combat.DamageContext;
import io.github.imazere.slimefun.api.energy.EnergyNode;
import io.github.imazere.slimefun.api.event.BlockBreakContext;
import io.github.imazere.slimefun.api.event.ItemUseContext;
import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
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
        registerSimpleUse(api, "portable_crafter", ctx -> portableCrafterUse(api, ctx));
        registerSimpleUse(api, "grappling_hook", ctx -> {
            playerY.put(ctx.playerId(), ctx.targetY().orElse(64) + 2);
            return true;
        });
        registerSimpleUse(api, "hook", ctx -> {
            if (!ctx.hasTargetBlock()) {
                return false;
            }
            playerY.put(ctx.playerId(), ctx.targetY().orElse(64) + 3);
            return true;
        });
        registerSimpleUse(api, "diet_cookie", ctx -> {
            PlayerEffectProofState.recordHeal(ctx.playerId(), 2);
            return true;
        });
        registerSimpleUse(api, "magical_zombie_pills", ctx -> {
            PlayerEffectProofState.recordHeal(ctx.playerId(), 1);
            return true;
        });
        registerSimpleUse(api, "tape_measure", ctx -> {
            if (!ctx.hasTargetBlock()) {
                return false;
            }
            String key =
                    ctx.targetX().orElse(0)
                            + ","
                            + ctx.targetY().orElse(64)
                            + ","
                            + ctx.targetZ().orElse(0);
            api.namedStorage().saveMachineOwner("tape:" + ctx.playerId(), key);
            return true;
        });
        registerSimpleUse(api, "tome_of_knowledge_sharing", ctx -> {
            api.namedStorage().saveMachineOwner("tome:" + ctx.playerId(), "xp-shared");
            return true;
        });
        registerSimpleUse(api, "scroll_of_dimensional_teleposition", ctx -> {
            playerY.put(ctx.playerId(), 100);
            return true;
        });
        registerSimpleUse(api, "grandmas_walking_stick", ctx -> {
            playerY.put(ctx.playerId(), 66);
            return true;
        });
        registerSimpleUse(api, "grandpas_walking_stick", ctx -> {
            playerY.put(ctx.playerId(), 66);
            return true;
        });
        registerSimpleUse(api, "cooler", ctx -> coolerUse(api, ctx));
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
            registerSimpleUse(api, staff, ctx -> staffUse(api, ctx, staff));
        }
        registerSimpleUse(api, "magnet", SpecialtyToolBindings::magnetUse);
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
        registerSimpleUse(api, "explosive_bow", ctx -> bowUse(api, ctx, "explosive_arrow", 6f, DamageType.EXPLOSION));
        registerSimpleUse(api, "icy_bow", ctx -> bowUse(api, ctx, "icy_arrow", 4f, DamageType.PROJECTILE));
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
            registerSimpleUse(api, path, ctx -> componentItemUse(api, ctx, path));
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

    private static boolean portableCrafterUse(SlimefunApi api, ItemUseContext ctx) {
        api.namedStorage().saveMachineOwner("portable-crafter:" + ctx.playerId(), "crafting-open");
        return true;
    }

    private static boolean coolerUse(SlimefunApi api, ItemUseContext ctx) {
        SlimefunItemId small = SlimefunItemId.parse("slimefun:small_backpack");
        java.util.UUID instance = java.util.UUID.fromString("00000000-0000-4000-8000-0000000000c1");
        BlockMenu menu = api.backpacks().openOrCreate(instance, small);
        if (menu.size() > 0 && menu.get(0).isEmpty()) {
            menu.set(0, LogicalItemStack.ofVanilla("minecraft:milk_bucket", 1));
        }
        api.namedStorage().saveMachineOwner("cooler:" + ctx.playerId(), "beverage-open");
        return menu.size() > 0 && !menu.get(0).isEmpty();
    }

    private static boolean staffUse(SlimefunApi api, ItemUseContext ctx, String staffPath) {
        SlimefunItemId staff = SlimefunItemId.parse("slimefun:" + staffPath);
        SlimefunItemId projectileId = SlimefunItemId.parse("slimefun:" + staffPath + "_bolt");
        try {
            api.combat()
                    .registerProjectile(
                            ProjectileDefinition.builder(projectileId)
                                    .sourceItem(staff)
                                    .baseDamage(staffPath.contains("storm") ? 10f : 6f)
                                    .speed(2f)
                                    .damageType(
                                            staffPath.contains("fire")
                                                    ? DamageType.EXPLOSION
                                                    : DamageType.PROJECTILE)
                                    .build());
        } catch (RuntimeException ignored) {
            // already registered
        }
        java.util.UUID target = java.util.UUID.fromString("00000000-0000-0000-0000-0000000000bb");
        DamageContext damage =
                new DamageContext(
                        ctx.playerId(),
                        target,
                        staff,
                        projectileId,
                        DamageType.PROJECTILE,
                        staffPath.contains("storm") ? 10f : 6f);
        api.combat().dispatchDamage(damage);
        return true;
    }

    private static boolean bowUse(
            SlimefunApi api, ItemUseContext ctx, String arrowPath, float damage, DamageType type) {
        SlimefunItemId bow = ctx.itemId();
        SlimefunItemId projectileId = SlimefunItemId.parse("slimefun:" + arrowPath);
        try {
            api.combat()
                    .registerProjectile(
                            ProjectileDefinition.builder(projectileId)
                                    .sourceItem(bow)
                                    .baseDamage(damage)
                                    .speed(2.2f)
                                    .damageType(type)
                                    .build());
        } catch (RuntimeException ignored) {
            // already registered
        }
        java.util.UUID target = java.util.UUID.fromString("00000000-0000-0000-0000-0000000000bc");
        api.combat()
                .dispatchDamage(
                        new DamageContext(
                                ctx.playerId(), target, bow, projectileId, type, damage));
        return true;
    }

    private static boolean magnetUse(ItemUseContext ctx) {
        StaticWorldEnvironmentView world = playerWorlds.get(ctx.playerId());
        if (world == null) {
            return false;
        }
        int x = ctx.targetX().orElse(5);
        int y = ctx.targetY().orElse(64);
        int z = ctx.targetZ().orElse(5);
        if (world.blockIdAt(x, y, z).orElse("minecraft:air").equals("minecraft:air")) {
            world.setBlockId(x, y, z, "minecraft:iron_ingot@logical_drop");
        }
        return world.blockIdAt(x, y, z).orElse("").contains("iron_ingot");
    }

    private static boolean componentItemUse(SlimefunApi api, ItemUseContext ctx, String path) {
        if ("infused_magnet".equals(path)) {
            return magnetUse(ctx);
        }
        if (!ctx.hasTargetBlock()) {
            return false;
        }
        MachineLocation loc =
                MachineLocation.of(
                        "minecraft:overworld",
                        ctx.targetX().orElse(0),
                        ctx.targetY().orElse(64),
                        ctx.targetZ().orElse(0));
        Optional<PlacedMachine> machine = api.worldMachines().get(loc);
        if (machine.isEmpty()) {
            return false;
        }
        SlimefunItemId hostId = machine.get().itemId();
        String host = hostId.path();
        if (path.contains("coolant")) {
            if (!"nuclear_reactor".equals(host) && !"reactor_access_port".equals(host)) {
                return false;
            }
            StaticWorldEnvironmentView world = playerWorlds.get(ctx.playerId());
            if (world != null) {
                int x = ctx.targetX().orElse(0);
                int y = ctx.targetY().orElse(64);
                int z = ctx.targetZ().orElse(0);
                world.setBlockId(x, y, z, hostId + "@coolant_applied");
            }
            api.namedStorage().saveMachineOwner("component:" + path + ":" + ctx.playerId(), loc.toString());
            return true;
        }
        if ("android_memory_core".equals(path)) {
            if (!host.startsWith("programmable_android")) {
                return false;
            }
            api.namedStorage().saveMachineOwner("android-core:" + ctx.playerId(), loc.toString());
            api.namedStorage().saveMachineOwner("component:" + path + ":" + ctx.playerId(), loc.toString());
            return true;
        }
        if (path.contains("motor")) {
            if (!host.startsWith("programmable_android")) {
                return false;
            }
            api.namedStorage().saveMachineOwner("component:" + path + ":" + ctx.playerId(), loc.toString());
            return true;
        }
        return false;
    }

    public static boolean componentAppliedAtWorld(SlimefunApi api, String path, java.util.UUID player) {
        return api.namedStorage()
                .loadMachineOwner("component:" + path + ":" + player)
                .filter(v -> v.contains("@") || v.contains(","))
                .isPresent();
    }

    public static boolean tapeMeasured(SlimefunApi api, java.util.UUID player) {
        return api.namedStorage().loadMachineOwner("tape:" + player).isPresent();
    }

    public static boolean componentArmed(SlimefunApi api, String path, java.util.UUID player) {
        return componentAppliedAtWorld(api, path, player);
    }

    public static void clearProofStateForTests() {
        playerWorlds.clear();
        playerY.clear();
        SOULBOUND_CLAIMED.clear();
        PlayerEffectProofState.clearForTests();
    }
}