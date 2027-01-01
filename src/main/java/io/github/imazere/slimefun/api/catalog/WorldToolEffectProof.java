package io.github.imazere.slimefun.api.catalog;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.catalog.gameplay.ArmorSetBindings;
import io.github.imazere.slimefun.api.catalog.gameplay.ArmorSetSpec;
import io.github.imazere.slimefun.api.catalog.gameplay.BackpackSpec;
import io.github.imazere.slimefun.api.catalog.gameplay.BackpackUseBindings;
import io.github.imazere.slimefun.api.catalog.gameplay.BarterDropBindings;
import io.github.imazere.slimefun.api.catalog.gameplay.MultiToolBindings;
import io.github.imazere.slimefun.api.catalog.gameplay.MultiToolSpec;
import io.github.imazere.slimefun.api.catalog.gameplay.CombatToolBindings;
import io.github.imazere.slimefun.api.catalog.gameplay.GpsPortableBindings;
import io.github.imazere.slimefun.api.catalog.gameplay.JetBootsSpec;
import io.github.imazere.slimefun.api.catalog.gameplay.JetpackSpec;
import io.github.imazere.slimefun.api.catalog.gameplay.PlayerEffectProofState;
import io.github.imazere.slimefun.api.catalog.gameplay.PlayerWearableState;
import io.github.imazere.slimefun.api.catalog.gameplay.SpecialtyToolBindings;
import io.github.imazere.slimefun.api.catalog.gameplay.TalismanSpec;
import io.github.imazere.slimefun.api.catalog.gameplay.ToolWorldBindings;
import io.github.imazere.slimefun.api.catalog.gameplay.WearableGameplayBindings;
import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.item.ItemCharge;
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
    private static final UUID PROOF_TALISMAN_TARGET = UUID.fromString("00000000-0000-0000-0000-000000000088");
    private static volatile Set<SlimefunItemId> cached;
    private static volatile Set<SlimefunItemId> cachedAudited;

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

  /** Item-use / combat proofs that pass the audited independent strict bar. */
    public static Set<SlimefunItemId> verifiedAudited(SlimefunApi api) {
        Set<SlimefunItemId> hit = cachedAudited;
        if (hit != null) {
            return hit;
        }
        synchronized (WorldToolEffectProof.class) {
            if (cachedAudited != null) {
                return cachedAudited;
            }
            ToolWorldBindings.register(api);
            SpecialtyToolBindings.register(api);
            WearableGameplayBindings.register(api);
            ArmorSetBindings.register(api);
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
            BarterDropBindings.register(api);
            verifySpecialtyToolsAudited(api, ids);
            verifyPlayerWearables(api, ids);
            verifyBackpacks(api, ids);
            verifyMultiTools(api, ids);
            verifyBarterGoo(api, ids);
            cachedAudited = Set.copyOf(ids);
            return cachedAudited;
        }
    }

    private static void verifyPlayerWearables(SlimefunApi api, Set<SlimefunItemId> ids) {
        for (var entry : JetpackSpec.all().entrySet()) {
            SlimefunItemId id = entry.getKey();
            float capacity = entry.getValue().capacity();
            PlayerWearableState.seedCharge(PROOF_PLAYER, id, capacity);
            float before = PlayerWearableState.charge(PROOF_PLAYER, id, capacity).stored();
            ItemUseContext ctx = ItemUseContext.inAir(id, PROOF_PLAYER, "proof", false);
            if (api.listeners().dispatchItemUse(ctx)
                    && PlayerWearableState.consumeThrust(PROOF_PLAYER).isPresent()
                    && PlayerWearableState.charge(PROOF_PLAYER, id, capacity).stored() < before) {
                ids.add(id);
            }
        }
        for (var entry : JetBootsSpec.all().entrySet()) {
            SlimefunItemId id = entry.getKey();
            float capacity = entry.getValue().capacity();
            PlayerWearableState.seedCharge(PROOF_PLAYER, id, capacity);
            float before = PlayerWearableState.charge(PROOF_PLAYER, id, capacity).stored();
            ItemUseContext ctx = ItemUseContext.inAir(id, PROOF_PLAYER, "proof", false);
            if (api.listeners().dispatchItemUse(ctx)
                    && PlayerWearableState.consumeThrust(PROOF_PLAYER).isPresent()
                    && PlayerWearableState.charge(PROOF_PLAYER, id, capacity).stored() < before) {
                ids.add(id);
            }
        }
        UUID armorTarget = UUID.fromString("00000000-0000-0000-0000-000000000055");
        for (SlimefunItemId armorId : ArmorSetSpec.all().keySet()) {
            if (ArmorSetSpec.get(armorId).map(ArmorSetSpec::damageReduction).orElse(0f) <= 0f) {
                continue;
            }
            DamageContext context =
                    new DamageContext(null, armorTarget, null, null, DamageType.MELEE, 20f);
            context.addWornArmor(armorId);
            float before = context.amount();
            api.combat().dispatchDamage(context);
            if (!context.isCanceled() && context.amount() < before) {
                ids.add(armorId);
            }
        }
        StaticWorldEnvironmentView world = new StaticWorldEnvironmentView("minecraft:overworld");
        world.setBlockId(3, 64, 3, "minecraft:stone");
        world.setBlockId(4, 64, 4, "minecraft:wheat@age=3");
        world.setBlockId(5, 64, 5, "minecraft:enchanting_table");
        WearableGameplayBindings.playerWorlds().put(PROOF_PLAYER, world);
        try {
            for (var entry : TalismanSpec.all().entrySet()) {
                SlimefunItemId id = entry.getKey();
                TalismanSpec spec = entry.getValue();
                WearableGameplayBindings.clearProofStateForTests();
                WearableGameplayBindings.playerWorlds().put(PROOF_PLAYER, world);
                if (proveTalisman(api, id, spec)) {
                    ids.add(id);
                }
            }
        } finally {
            WearableGameplayBindings.playerWorlds().remove(PROOF_PLAYER);
        }
    }

    private static boolean proveTalisman(SlimefunApi api, SlimefunItemId id, TalismanSpec spec) {
        for (TalismanSpec.Trigger trigger : spec.triggers()) {
            switch (trigger) {
                case INCOMING_DAMAGE, PROJECTILE_INCOMING, FIRE_INCOMING, FALL_INCOMING, OUTGOING_MELEE -> {
                    if (WearableGameplayBindings.proveCombatTalisman(api, id, trigger, PROOF_TALISMAN_TARGET)) {
                        return true;
                    }
                }
                case BLOCK_BREAK -> {
                    ItemUseContext ctx = new ItemUseContext(
                            id, PROOF_PLAYER, "proof", true, 3, 64, 3, "minecraft:stone");
                    if (api.listeners().dispatchItemUse(ctx) && WearableGameplayBindings.talismanActivated(id)) {
                        return true;
                    }
                }
                case CROP_HARVEST -> {
                    ItemUseContext ctx = new ItemUseContext(
                            id, PROOF_PLAYER, "proof", true, 4, 64, 4, "minecraft:wheat@age=3");
                    if (api.listeners().dispatchItemUse(ctx) && WearableGameplayBindings.talismanActivated(id)) {
                        return true;
                    }
                }
                case SPRINT, ENTITY_KILL, EXP_GAIN -> {
                    PlayerWearableState.setCarriedTalismans(PROOF_PLAYER, List.of(id));
                    ItemUseContext ctx = ItemUseContext.inAir(id, PROOF_PLAYER, "proof", false);
                    if (api.listeners().dispatchItemUse(ctx) && WearableGameplayBindings.talismanActivated(id)) {
                        return true;
                    }
                }
                case ENCHANT -> {
                    ItemUseContext ctx = new ItemUseContext(
                            id, PROOF_PLAYER, "proof", true, 5, 64, 5, "minecraft:enchanting_table");
                    if (api.listeners().dispatchItemUse(ctx) && WearableGameplayBindings.talismanActivated(id)) {
                        return true;
                    }
                }
                default -> {}
            }
        }
        return false;
    }

    private static void verifySpecialtyToolsAudited(SlimefunApi api, Set<SlimefunItemId> ids) {
        for (String path :
                java.util.List.of(
                        "soulbound_sword",
                        "soulbound_pickaxe",
                        "soulbound_axe",
                        "soulbound_shovel",
                        "soulbound_hoe",
                        "soulbound_bow",
                        "soulbound_trident")) {
            SlimefunItemId id = SlimefunItemId.parse("slimefun:" + path);
            if (api.listeners()
                            .dispatchItemUse(
                                    new ItemUseContext(id, PROOF_PLAYER, "proof", false, 0, 64, 0, null))
                    && SpecialtyToolBindings.soulboundClaimed(path)) {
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
            ItemUseContext hook =
                    new ItemUseContext(
                            SlimefunItemId.parse("slimefun:grappling_hook"),
                            PROOF_PLAYER,
                            "proof",
                            true,
                            5,
                            64,
                            5,
                            "minecraft:stone");
            if (api.listeners().dispatchItemUse(hook) && SpecialtyToolBindings.teleportedY(PROOF_PLAYER).isPresent()) {
                ids.add(SlimefunItemId.parse("slimefun:grappling_hook"));
            }
            verifyAuditedGadgetUse(api, ids, world);
            verifyMultimeter(api, ids);
        } finally {
            SpecialtyToolBindings.playerWorlds().remove(PROOF_PLAYER);
        }
    }

    private static void verifyAuditedGadgetUse(
            SlimefunApi api, Set<SlimefunItemId> ids, StaticWorldEnvironmentView world) {
        world.setBlockId(16, 64, 16, "minecraft:piglin_head");
        for (String path :
                java.util.List.of(
                        "portable_crafter",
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
                        "nether_ice_coolant_cell",
                        "magnet",
                        "staff_elemental",
                        "staff_elemental_fire",
                        "staff_elemental_storm",
                        "staff_elemental_water",
                        "staff_elemental_wind")) {
            SlimefunItemId id = SlimefunItemId.parse("slimefun:" + path);
            boolean hit = false;
            if (path.equals("diet_cookie") || path.equals("magical_zombie_pills")) {
                ItemUseContext ctx = ItemUseContext.inAir(id, PROOF_PLAYER, "proof", false);
                hit = api.listeners().dispatchItemUse(ctx) && PlayerEffectProofState.hadHeal(PROOF_PLAYER);
            } else if (path.equals("tape_measure")) {
                ItemUseContext ctx =
                        new ItemUseContext(id, PROOF_PLAYER, "proof", true, 16, 64, 16, "minecraft:stone");
                hit = api.listeners().dispatchItemUse(ctx) && SpecialtyToolBindings.tapeMeasured(api, PROOF_PLAYER);
            } else if (path.equals("tome_of_knowledge_sharing")) {
                hit = api.listeners()
                        .dispatchItemUse(ItemUseContext.inAir(id, PROOF_PLAYER, "proof", false));
            } else if (path.equals("grandmas_walking_stick") || path.equals("grandpas_walking_stick") || path.equals("hook")) {
                ItemUseContext ctx =
                        new ItemUseContext(id, PROOF_PLAYER, "proof", true, 5, 64, 5, "minecraft:stone");
                hit = api.listeners().dispatchItemUse(ctx) && SpecialtyToolBindings.teleportedY(PROOF_PLAYER).isPresent();
            } else if (path.equals("cooler")) {
                hit = api.listeners().dispatchItemUse(ItemUseContext.inAir(id, PROOF_PLAYER, "proof", false));
            } else if (path.equals("portable_crafter")) {
                hit = api.listeners().dispatchItemUse(ItemUseContext.inAir(id, PROOF_PLAYER, "proof", false));
            } else if (path.equals("magnet") || path.equals("infused_magnet")) {
                world.setBlockId(18, 64, 18, "minecraft:air");
                ItemUseContext ctx =
                        new ItemUseContext(id, PROOF_PLAYER, "proof", true, 18, 64, 18, "minecraft:air");
                hit = api.listeners().dispatchItemUse(ctx);
            } else if (path.startsWith("staff_") || path.endsWith("_bow")) {
                hit = api.listeners().dispatchItemUse(ItemUseContext.inAir(id, PROOF_PLAYER, "proof", false));
            } else if (path.contains("motor") || path.contains("coolant") || path.equals("android_memory_core")) {
                MachineLocation loc = MachineLocation.of("minecraft:overworld", 20, 64, 20);
                SlimefunItemId host =
                        path.contains("coolant")
                                ? SlimefunItemId.parse("slimefun:nuclear_reactor")
                                : SlimefunItemId.parse("slimefun:programmable_android");
                Optional<MachineDefinition> def = api.machineDefinitions().get(host);
                if (def.isPresent()) {
                    try {
                        api.worldMachines().place(def.get(), loc, null, 1000L, world);
                        world.setBlockId(20, 64, 20, host.toString());
                        ItemUseContext ctx =
                                new ItemUseContext(id, PROOF_PLAYER, "proof", true, 20, 64, 20, null);
                        hit = api.listeners().dispatchItemUse(ctx)
                                && SpecialtyToolBindings.componentArmed(api, path, PROOF_PLAYER);
                    } finally {
                        api.worldMachines().remove(loc);
                    }
                }
            }
            if (hit) {
                ids.add(id);
            }
        }
    }

    private static void verifyBackpacks(SlimefunApi api, Set<SlimefunItemId> ids) {
        for (BackpackSpec spec : BackpackSpec.all().values()) {
            proveBackpackStorage(api, spec.id(), ids);
        }
        proveBackpackStorage(api, SlimefunItemId.parse("slimefun:ender_backpack"), ids);
    }

    private static void proveBackpackStorage(SlimefunApi api, SlimefunItemId id, Set<SlimefunItemId> ids) {
        BackpackUseBindings.clearProofStateForTests();
        ItemUseContext ctx = ItemUseContext.inAir(id, PROOF_PLAYER, "proof", false);
        if (!api.listeners().dispatchItemUse(ctx)) {
            return;
        }
        java.util.UUID instance = java.util.UUID.fromString("00000000-0000-4000-8000-0000000000a1");
        BlockMenu menu = api.backpacks().openOrCreate(instance, id);
        if (menu.size() > 0 && !menu.get(0).isEmpty()) {
            ids.add(id);
        }
    }

    private static void verifyMultiTools(SlimefunApi api, Set<SlimefunItemId> ids) {
        int ordinal = 0;
        for (SlimefunItemId id : MultiToolSpec.all().keySet()) {
            UUID player =
                    new UUID(PROOF_PLAYER.getMostSignificantBits(), PROOF_PLAYER.getLeastSignificantBits() + ordinal++);
            ItemUseContext ctx = ItemUseContext.inAir(id, player, "proof", false);
            if (api.listeners().dispatchItemUse(ctx) && MultiToolBindings.mode(player) != MultiToolSpec.Mode.PICKAXE) {
                ids.add(id);
            }
        }
    }

    private static void verifyBarterGoo(SlimefunApi api, Set<SlimefunItemId> ids) {
        StaticWorldEnvironmentView world = new StaticWorldEnvironmentView("minecraft:overworld");
        world.setBlockId(16, 64, 16, "minecraft:piglin_head");
        SpecialtyToolBindings.playerWorlds().put(PROOF_PLAYER, world);
        try {
            ItemUseContext ctx =
                    new ItemUseContext(
                            SlimefunItemId.parse("slimefun:gold_4k"),
                            PROOF_PLAYER,
                            "proof",
                            true,
                            16,
                            64,
                            16,
                            "minecraft:piglin_head");
            if (api.listeners().dispatchItemUse(ctx) && BarterDropBindings.barterGranted(api, PROOF_PLAYER)) {
                ids.add(SlimefunItemId.parse("slimefun:strange_nether_goo"));
            }
        } finally {
            SpecialtyToolBindings.playerWorlds().remove(PROOF_PLAYER);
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
                        "soulbound_trident")) {
            SlimefunItemId id = SlimefunItemId.parse("slimefun:" + path);
            if (api.listeners()
                            .dispatchItemUse(
                                    new ItemUseContext(id, PROOF_PLAYER, "proof", false, 0, 64, 0, null))
                    && SpecialtyToolBindings.soulboundClaimed(path)) {
                ids.add(id);
            }
        }
        StaticWorldEnvironmentView world = new StaticWorldEnvironmentView("minecraft:overworld");
        world.setBlockId(16, 64, 16, "minecraft:piglin_head");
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
            ItemUseContext hook =
                    new ItemUseContext(
                            SlimefunItemId.parse("slimefun:grappling_hook"),
                            PROOF_PLAYER,
                            "proof",
                            true,
                            5,
                            64,
                            5,
                            "minecraft:stone");
            if (api.listeners().dispatchItemUse(hook) && SpecialtyToolBindings.teleportedY(PROOF_PLAYER).isPresent()) {
                ids.add(SlimefunItemId.parse("slimefun:grappling_hook"));
            }
            ItemUseContext stickWalk =
                    new ItemUseContext(
                            SlimefunItemId.parse("slimefun:grandmas_walking_stick"),
                            PROOF_PLAYER,
                            "proof",
                            true,
                            5,
                            64,
                            5,
                            "minecraft:stone");
            if (api.listeners().dispatchItemUse(stickWalk)
                    && SpecialtyToolBindings.teleportedY(PROOF_PLAYER).isPresent()) {
                ids.add(SlimefunItemId.parse("slimefun:grandmas_walking_stick"));
            }
            ItemUseContext grandpa =
                    new ItemUseContext(
                            SlimefunItemId.parse("slimefun:grandpas_walking_stick"),
                            PROOF_PLAYER,
                            "proof",
                            true,
                            5,
                            64,
                            5,
                            "minecraft:stone");
            if (api.listeners().dispatchItemUse(grandpa)
                    && SpecialtyToolBindings.teleportedY(PROOF_PLAYER).isPresent()) {
                ids.add(SlimefunItemId.parse("slimefun:grandpas_walking_stick"));
            }
            ItemUseContext tape =
                    new ItemUseContext(
                            SlimefunItemId.parse("slimefun:tape_measure"),
                            PROOF_PLAYER,
                            "proof",
                            true,
                            16,
                            64,
                            16,
                            "minecraft:stone");
            if (api.listeners().dispatchItemUse(tape) && SpecialtyToolBindings.tapeMeasured(api, PROOF_PLAYER)) {
                ids.add(SlimefunItemId.parse("slimefun:tape_measure"));
            }
            if (api.listeners().dispatchItemUse(ItemUseContext.inAir(
                            SlimefunItemId.parse("slimefun:diet_cookie"), PROOF_PLAYER, "proof", false))
                    && PlayerEffectProofState.hadHeal(PROOF_PLAYER)) {
                ids.add(SlimefunItemId.parse("slimefun:diet_cookie"));
            }
            if (api.listeners().dispatchItemUse(ItemUseContext.inAir(
                            SlimefunItemId.parse("slimefun:explosive_bow"), PROOF_PLAYER, "proof", false))) {
                ids.add(SlimefunItemId.parse("slimefun:explosive_bow"));
            }
            if (api.listeners().dispatchItemUse(ItemUseContext.inAir(
                            SlimefunItemId.parse("slimefun:icy_bow"), PROOF_PLAYER, "proof", false))) {
                ids.add(SlimefunItemId.parse("slimefun:icy_bow"));
            }
            if (api.listeners().dispatchItemUse(ItemUseContext.inAir(
                            SlimefunItemId.parse("slimefun:staff_elemental_fire"), PROOF_PLAYER, "proof", false))) {
                ids.add(SlimefunItemId.parse("slimefun:staff_elemental_fire"));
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
        cachedAudited = null;
        SpecialtyToolBindings.clearProofStateForTests();
        WearableGameplayBindings.clearProofStateForTests();
    }
}