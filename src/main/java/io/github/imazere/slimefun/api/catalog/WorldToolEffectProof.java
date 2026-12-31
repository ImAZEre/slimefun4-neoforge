package io.github.imazere.slimefun.api.catalog;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.catalog.gameplay.CombatToolBindings;
import io.github.imazere.slimefun.api.catalog.gameplay.GpsPortableBindings;
import io.github.imazere.slimefun.api.catalog.gameplay.SpecialtyToolBindings;
import io.github.imazere.slimefun.api.catalog.gameplay.ToolWorldBindings;
import io.github.imazere.slimefun.api.machine.MachineDefinition;
import io.github.imazere.slimefun.api.machine.MachineLocation;
import io.github.imazere.slimefun.api.combat.DamageContext;
import io.github.imazere.slimefun.api.combat.DamageType;
import io.github.imazere.slimefun.api.event.BlockBreakContext;
import io.github.imazere.slimefun.api.event.ItemUseContext;
import io.github.imazere.slimefun.api.geo.ChunkGeoSupplies;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.world.StaticWorldEnvironmentView;

public final class WorldToolEffectProof {
    private static final UUID PROOF_PLAYER = UUID.fromString("00000000-0000-0000-0000-000000000077");
    private static volatile Set<SlimefunItemId> cached;

    private WorldToolEffectProof() {}

    public static Set<SlimefunItemId> verified(SlimefunApi api) {
        Set<SlimefunItemId> hit = cached;
        if (hit != null) {
            return hit;
        }
        synchronized (WorldToolEffectProof.class) {
            if (cached != null) {
                return cached;
            }
            ToolWorldBindings.register(api);
            SpecialtyToolBindings.register(api);
            Set<SlimefunItemId> ids = new HashSet<>();
            verifyPan(api, ids, "gold_pan", "minecraft:gravel");
            verifyPan(api, ids, "nether_gold_pan", "minecraft:soul_sand");
            verifyGeoScanner(api, ids, "portable_geo_scanner");
            verifyGeoScanner(api, ids, "gps_geo_scanner");
            verifyGpsPortable(api, ids);
            verifyExplosive(api, ids, "explosive_pickaxe", true);
            verifyExplosive(api, ids, "explosive_shovel", false);
            verifyVein(api, ids);
            verifyInfernal(api, ids);
            verifyCombatTools(api, ids);
            verifyPortable(api, ids, "portable_dustbin");
            verifySpecialtyTools(api, ids);
            cached = Set.copyOf(ids);
            return cached;
        }
    }

    private static void verifyPan(
            SlimefunApi api, Set<SlimefunItemId> ids, String path, String blockId) {
        StaticWorldEnvironmentView world = new StaticWorldEnvironmentView("minecraft:overworld");
        world.setBlockId(4, 64, 4, blockId);
        ToolWorldBindings.playerWorlds().put(PROOF_PLAYER, world);
        try {
            SlimefunItemId id = SlimefunItemId.parse("slimefun:" + path);
            ItemUseContext ctx =
                    new ItemUseContext(id, PROOF_PLAYER, "proof", true, 4, 64, 4, blockId);
            if (api.listeners().dispatchItemUse(ctx)
                    && world.blockIdAt(4, 64, 4).orElse("").equals("minecraft:air")) {
                ids.add(id);
            }
        } finally {
            ToolWorldBindings.playerWorlds().remove(PROOF_PLAYER);
        }
    }

    private static void verifyGeoScanner(SlimefunApi api, Set<SlimefunItemId> ids, String path) {
        SlimefunItemId id = SlimefunItemId.parse("slimefun:" + path);
        ItemUseContext ctx = new ItemUseContext(id, PROOF_PLAYER, "proof", true, 32, 64, 32, null);
        if (api.listeners().dispatchItemUse(ctx)) {
            ChunkGeoSupplies.ChunkKey chunk = new ChunkGeoSupplies.ChunkKey("minecraft:overworld", 2, 2);
            if (api.geoSupplies().isScanned(chunk)) {
                ids.add(id);
            }
        }
    }

    private static void verifyGpsPortable(SlimefunApi api, Set<SlimefunItemId> ids) {
        SlimefunItemId marker = SlimefunItemId.parse("slimefun:gps_marker_tool");
        ItemUseContext mark = new ItemUseContext(marker, PROOF_PLAYER, "proof", true, 10, 70, 10, null);
        if (!api.listeners().dispatchItemUse(mark)) {
            return;
        }
        ids.add(marker);
        SlimefunItemId portable = SlimefunItemId.parse("slimefun:portable_teleporter");
        if (api.listeners().dispatchItemUse(
                new ItemUseContext(portable, PROOF_PLAYER, "proof", false, 0, 64, 0, null))) {
            ids.add(portable);
        }
        SlimefunItemId emergency = SlimefunItemId.parse("slimefun:gps_emergency_transmitter");
        if (api.listeners().dispatchItemUse(
                new ItemUseContext(emergency, PROOF_PLAYER, "proof", false, 0, 64, 0, null))) {
            ids.add(emergency);
        }
    }

    private static void verifyExplosive(
            SlimefunApi api, Set<SlimefunItemId> ids, String path, boolean pick) {
        StaticWorldEnvironmentView world = new StaticWorldEnvironmentView("minecraft:overworld");
        world.setBlockId(5, 64, 5, "minecraft:stone");
        world.setBlockId(6, 64, 5, "minecraft:stone");
        if (pick) {
            world.setBlockId(5, 65, 5, "minecraft:stone");
        }
        ToolWorldBindings.playerWorlds().put(PROOF_PLAYER, world);
        try {
            SlimefunItemId id = SlimefunItemId.parse("slimefun:" + path);
            BlockBreakContext ctx = new BlockBreakContext(
                    PROOF_PLAYER,
                    "proof",
                    5,
                    64,
                    5,
                    "minecraft:stone",
                    null,
                    id);
            if (api.listeners().dispatchBlockBreak(ctx)) {
                ids.add(id);
            }
        } finally {
            ToolWorldBindings.playerWorlds().remove(PROOF_PLAYER);
        }
    }

    private static void verifyVein(SlimefunApi api, Set<SlimefunItemId> ids) {
        StaticWorldEnvironmentView world = new StaticWorldEnvironmentView("minecraft:overworld");
        world.setBlockId(8, 64, 8, "minecraft:iron_ore");
        world.setBlockId(9, 64, 8, "minecraft:iron_ore");
        ToolWorldBindings.playerWorlds().put(PROOF_PLAYER, world);
        try {
            SlimefunItemId vein = SlimefunItemId.parse("slimefun:pickaxe_of_vein_mining");
            SlimefunItemId seismic = SlimefunItemId.parse("slimefun:seismic_axe");
            BlockBreakContext veinCtx = new BlockBreakContext(
                    PROOF_PLAYER, "proof", 8, 64, 8, "minecraft:iron_ore", null, vein);
            if (api.listeners().dispatchBlockBreak(veinCtx)) {
                ids.add(vein);
            }
            world.setBlockId(12, 64, 12, "minecraft:oak_log");
            world.setBlockId(13, 64, 12, "minecraft:oak_log");
            BlockBreakContext seismicCtx = new BlockBreakContext(
                    PROOF_PLAYER, "proof", 12, 64, 12, "minecraft:oak_log", null, seismic);
            if (api.listeners().dispatchBlockBreak(seismicCtx)) {
                ids.add(seismic);
            }
        } finally {
            ToolWorldBindings.playerWorlds().remove(PROOF_PLAYER);
        }
    }

    private static void verifyInfernal(SlimefunApi api, Set<SlimefunItemId> ids) {
        StaticWorldEnvironmentView world = new StaticWorldEnvironmentView("minecraft:overworld");
        world.setBlockId(6, 64, 6, "minecraft:wheat@age=2");
        ToolWorldBindings.playerWorlds().put(PROOF_PLAYER, world);
        try {
            SlimefunItemId id = SlimefunItemId.parse("slimefun:infernal_bonemeal");
            ItemUseContext ctx =
                    new ItemUseContext(id, PROOF_PLAYER, "proof", true, 6, 64, 6, "minecraft:wheat@age=2");
            if (api.listeners().dispatchItemUse(ctx)
                    && world.blockIdAt(6, 64, 6).orElse("").contains("@age=3")) {
                ids.add(id);
            }
        } finally {
            ToolWorldBindings.playerWorlds().remove(PROOF_PLAYER);
        }
    }

    private static void verifyCombatTools(SlimefunApi api, Set<SlimefunItemId> ids) {
        UUID target = UUID.fromString("00000000-0000-0000-0000-000000000091");
        SlimefunItemId blade = SlimefunItemId.parse("slimefun:blade_of_vampires");
        DamageContext bladeCtx = new DamageContext(
                PROOF_PLAYER, target, blade, null, DamageType.MELEE, 8f);
        api.combat().dispatchDamage(bladeCtx);
        if (CombatToolBindings.vampireProc()) {
            ids.add(blade);
        }
        SlimefunItemId behead = SlimefunItemId.parse("slimefun:sword_of_beheading");
        DamageContext beheadCtx = new DamageContext(
                PROOF_PLAYER, target, behead, null, DamageType.MELEE, 8f);
        api.combat().dispatchDamage(beheadCtx);
        if (CombatToolBindings.beheadProc()) {
            ids.add(behead);
        }
    }

    private static void verifyPortable(SlimefunApi api, Set<SlimefunItemId> ids, String path) {
        SlimefunItemId id = SlimefunItemId.parse("slimefun:" + path);
        if (api.listeners()
                .dispatchItemUse(new ItemUseContext(id, PROOF_PLAYER, "proof", false, 0, 64, 0, null))) {
            ids.add(id);
        }
    }

    private static void verifySpecialtyTools(SlimefunApi api, Set<SlimefunItemId> ids) {
        for (String path :
                java.util.List.of(
                        "soulbound_sword",
                        "soulbound_pickaxe",
                        "soulbound_axe",
                        "soulbound_shovel",
                        "soulbound_hoe",
                        "soulbound_bow",
                        "soulbound_trident",
                        "portable_crafter",
                        "grappling_hook",
                        "hook",
                        "diet_cookie",
                        "magical_zombie_pills",
                        "tape_measure",
                        "tome_of_knowledge_sharing",
                        "grandmas_walking_stick",
                        "grandpas_walking_stick",
                        "cooler",
                        "explosive_bow",
                        "icy_bow",
                        "cargo_motor",
                        "crafting_motor",
                        "electric_motor",
                        "android_memory_core",
                        "infused_magnet",
                        "reactor_collant_cell",
                        "nether_ice_coolant_cell")) {
            SlimefunItemId id = SlimefunItemId.parse("slimefun:" + path);
            if (path.startsWith("soulbound_")) {
                if (api.listeners()
                        .dispatchItemUse(new ItemUseContext(id, PROOF_PLAYER, "proof", false, 0, 64, 0, null))) {
                    if (SpecialtyToolBindings.soulboundClaimed(path)) {
                        ids.add(id);
                    }
                }
                continue;
            }
            if (api.listeners()
                    .dispatchItemUse(new ItemUseContext(id, PROOF_PLAYER, "proof", false, 0, 64, 0, null))) {
                ids.add(id);
            }
        }
        for (String staff :
                java.util.List.of(
                        "staff_elemental",
                        "staff_elemental_fire",
                        "staff_elemental_storm",
                        "staff_elemental_water",
                        "staff_elemental_wind")) {
            SlimefunItemId id = SlimefunItemId.parse("slimefun:" + staff);
            if (api.listeners()
                    .dispatchItemUse(new ItemUseContext(id, PROOF_PLAYER, "proof", false, 0, 64, 0, null))) {
                ids.add(id);
            }
        }
        StaticWorldEnvironmentView world = new StaticWorldEnvironmentView("minecraft:overworld");
        world.setBlockId(7, 64, 7, "minecraft:iron_ore");
        world.setBlockId(8, 64, 7, "minecraft:iron_ore");
        world.setBlockId(9, 65, 7, "minecraft:oak_log");
        world.setBlockId(9, 66, 7, "minecraft:oak_log");
        world.setBlockId(10, 64, 7, "minecraft:stone");
        world.setBlockId(11, 64, 7, "minecraft:stone");
        world.setBlockId(12, 64, 7, "minecraft:spawner");
        SpecialtyToolBindings.playerWorlds().put(PROOF_PLAYER, world);
        try {
            verifyBreakTool(api, ids, "smelters_pickaxe", 7, 64, 7, "minecraft:iron_ore");
            verifyBreakTool(api, ids, "lumber_axe", 9, 65, 7, "minecraft:oak_log");
            verifyBreakTool(api, ids, "cobalt_pickaxe", 10, 64, 7, "minecraft:stone");
            verifyBreakTool(api, ids, "pickaxe_of_containment", 12, 64, 7, "minecraft:spawner");
            world.setBlockId(14, 64, 14, "minecraft:iron_ore");
            ItemUseContext seeker =
                    new ItemUseContext(
                            SlimefunItemId.parse("slimefun:pickaxe_of_the_seeker"),
                            PROOF_PLAYER,
                            "proof",
                            true,
                            14,
                            64,
                            14,
                            "minecraft:iron_ore");
            if (api.listeners().dispatchItemUse(seeker)) {
                ids.add(SlimefunItemId.parse("slimefun:pickaxe_of_the_seeker"));
            }
            ItemUseContext climb =
                    new ItemUseContext(
                            SlimefunItemId.parse("slimefun:climbing_pick"),
                            PROOF_PLAYER,
                            "proof",
                            true,
                            5,
                            64,
                            5,
                            "minecraft:stone");
            if (api.listeners().dispatchItemUse(climb) && SpecialtyToolBindings.teleportedY(PROOF_PLAYER).isPresent()) {
                ids.add(SlimefunItemId.parse("slimefun:climbing_pick"));
            }
            ItemUseContext scroll =
                    new ItemUseContext(
                            SlimefunItemId.parse("slimefun:scroll_of_dimensional_teleposition"),
                            PROOF_PLAYER,
                            "proof",
                            false,
                            0,
                            64,
                            0,
                            null);
            if (api.listeners().dispatchItemUse(scroll) && SpecialtyToolBindings.teleportedY(PROOF_PLAYER).isPresent()) {
                ids.add(SlimefunItemId.parse("slimefun:scroll_of_dimensional_teleposition"));
            }
            ItemUseContext eye =
                    new ItemUseContext(
                            SlimefunItemId.parse("slimefun:magic_eye_of_ender"),
                            PROOF_PLAYER,
                            "proof",
                            true,
                            32,
                            64,
                            32,
                            null);
            if (api.listeners().dispatchItemUse(eye)) {
                ids.add(SlimefunItemId.parse("slimefun:magic_eye_of_ender"));
            }
        } finally {
            SpecialtyToolBindings.playerWorlds().remove(PROOF_PLAYER);
        }
        verifyMultimeter(api, ids);
    }

    private static void verifyBreakTool(
            SlimefunApi api,
            Set<SlimefunItemId> ids,
            String path,
            int x,
            int y,
            int z,
            String blockId) {
        SlimefunItemId id = SlimefunItemId.parse("slimefun:" + path);
        BlockBreakContext ctx = new BlockBreakContext(PROOF_PLAYER, "proof", x, y, z, blockId, null, id);
        if (api.listeners().dispatchBlockBreak(ctx)) {
            ids.add(id);
        }
    }

    private static void verifyMultimeter(SlimefunApi api, Set<SlimefunItemId> ids) {
        SlimefunItemId cap = SlimefunItemId.parse("slimefun:small_capacitor");
        MachineLocation loc = MachineLocation.of("minecraft:overworld", 20, 64, 20);
        Optional<MachineDefinition> def = api.machineDefinitions().get(cap);
        if (def.isEmpty()) {
            return;
        }
        try {
            api.worldMachines().place(def.get(), loc, null, 0L, new StaticWorldEnvironmentView("minecraft:overworld"));
            ItemUseContext ctx =
                    new ItemUseContext(
                            SlimefunItemId.parse("slimefun:multimeter"),
                            PROOF_PLAYER,
                            "proof",
                            true,
                            20,
                            64,
                            20,
                            null);
            if (api.listeners().dispatchItemUse(ctx)) {
                ids.add(SlimefunItemId.parse("slimefun:multimeter"));
            }
        } finally {
            api.worldMachines().remove(loc);
        }
    }

    static void clearCacheForTests() {
        cached = null;
        SpecialtyToolBindings.clearProofStateForTests();
    }
}