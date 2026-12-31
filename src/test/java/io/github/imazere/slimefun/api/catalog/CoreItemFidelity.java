package io.github.imazere.slimefun.api.catalog;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.recipe.RecipeIngredient;
import io.github.imazere.slimefun.api.recipe.RecipeMatcher;
import io.github.imazere.slimefun.api.recipe.RecipeType;
import io.github.imazere.slimefun.api.recipe.SlimefunRecipe;
import net.neoforged.neoforge.registries.DeferredRegister;

import io.github.imazere.slimefun.bridge.catalog.CoreGameplayBindings;
import io.github.imazere.slimefun.bridge.item.MinecraftItemBridge;

/** Strict per-item fidelity scoring for the upstream 534-id roster. */
public final class CoreItemFidelity {
    public enum Status {
        FULL,
        PARTIAL,
        MISSING,
        INTENTIONAL
    }

    public record Snapshot(
            Map<Status, Integer> counts,
            Map<String, Status> byPath,
            int recipeCount,
            int obtainable,
            int matcherOk,
            int matcherFail) {}

    /** Why roster items are not FULL (for prioritizing gameplay vs obtainability work). */
    public record GapReport(
            int partialCount,
            List<String> notObtainable,
            List<String> noRecipe,
            List<String> noGameplay,
            List<String> recipeMismatch) {}

    public static GapReport gapReport(SlimefunApi api) {
        DeferredRegister.Items items = DeferredRegister.createItems("slimefun");
        DeferredRegister.Blocks blocks = DeferredRegister.createBlocks("slimefun");
        MinecraftItemBridge bridge = new MinecraftItemBridge("slimefun", items, blocks);
        CoreGameplayBindings bindings = CoreGameplayBindings.apply(api, bridge);
        Set<SlimefunItemId> roster = upstreamRoster(api);
        Set<SlimefunItemId> obtainable = survivalObtainable(api, roster);
        Set<SlimefunItemId> gameplay = gameplayIds(bindings, api);
        List<String> notObtainable = new ArrayList<>();
        List<String> noRecipe = new ArrayList<>();
        List<String> noGameplay = new ArrayList<>();
        List<String> recipeMismatch = new ArrayList<>();
        int partial = 0;
        for (SlimefunItemId id : roster) {
            String path = id.path();
            if (INTENTIONAL.contains(path)) {
                continue;
            }
            if (isFull(path, id, api, obtainable, gameplay)) {
                continue;
            }
            if (api.catalog().get(id).isEmpty()) {
                continue;
            }
            partial++;
            if (!obtainable.contains(id)) {
                notObtainable.add(path);
                continue;
            }
            if (api.recipes().byResult(id).isEmpty()) {
                noRecipe.add(path);
                continue;
            }
            if (!gameplay.contains(id) && !api.foods().get(id).isPresent()) {
                noGameplay.add(path);
                continue;
            }
            recipeMismatch.add(path);
        }
        return new GapReport(partial, notObtainable, noRecipe, noGameplay, recipeMismatch);
    }

    private CoreItemFidelity() {}

    private static final Set<String> INTENTIONAL = Set.of(
            "carbon_chunk",
            "chain",
            "debug_fish",
            "gps_activation_device_personal",
            "gps_activation_device_shared",
            "gps_teleportation_matrix",
            "gps_teleporter_pylon",
            "ignition_chamber",
            "necrotic_skull",
            "rainbow_clay",
            "rainbow_clay_halloween",
            "rainbow_clay_valentine",
            "rainbow_clay_xmas",
            "rainbow_concrete",
            "rainbow_concrete_halloween",
            "rainbow_concrete_valentine",
            "rainbow_concrete_xmas",
            "rainbow_glass",
            "rainbow_glass_halloween",
            "rainbow_glass_pane",
            "rainbow_glass_pane_halloween",
            "rainbow_glass_pane_valentine",
            "rainbow_glass_pane_xmas",
            "rainbow_glass_valentine",
            "rainbow_glass_xmas",
            "rainbow_glazed_terracotta",
            "rainbow_glazed_terracotta_halloween",
            "rainbow_glazed_terracotta_valentine",
            "rainbow_glazed_terracotta_xmas",
            "rainbow_leather",
            "rainbow_wool",
            "rainbow_wool_halloween",
            "rainbow_wool_valentine",
            "rainbow_wool_xmas",
            "solar_panel");

    public static Snapshot analyze(SlimefunApi api) {
        DeferredRegister.Items items = DeferredRegister.createItems("slimefun");
        DeferredRegister.Blocks blocks = DeferredRegister.createBlocks("slimefun");
        MinecraftItemBridge bridge = new MinecraftItemBridge("slimefun", items, blocks);
        CoreGameplayBindings bindings = CoreGameplayBindings.apply(api, bridge);
        Set<SlimefunItemId> roster = upstreamRoster(api);
        Set<SlimefunItemId> obtainable = survivalObtainable(api, roster);
        Set<SlimefunItemId> gameplay = gameplayIds(bindings, api);
        int matcherOk = 0;
        int matcherFail = 0;
        Map<String, Status> byPath = new HashMap<>();
        Map<Status, Integer> counts = new HashMap<>();
        for (Status s : Status.values()) {
            counts.put(s, 0);
        }
        for (SlimefunItemId id : roster) {
            String path = id.path();
            Status status;
            if (INTENTIONAL.contains(path)) {
                status = Status.INTENTIONAL;
            } else if (isFull(path, id, api, obtainable, gameplay)) {
                status = Status.FULL;
            } else if (api.catalog().get(id).isPresent()) {
                status = Status.PARTIAL;
            } else {
                status = Status.MISSING;
            }
            byPath.put(path, status);
            counts.put(status, counts.get(status) + 1);
        }
        for (SlimefunRecipe recipe : api.recipes().recipes()) {
            if (!roster.contains(recipe.result())) {
                continue;
            }
            if (recipeMatches(api, recipe)) {
                matcherOk++;
            } else {
                matcherFail++;
            }
        }
        return new Snapshot(counts, byPath, api.recipes().size(), obtainable.size(), matcherOk, matcherFail);
    }

    private static boolean isFull(
            String path,
            SlimefunItemId id,
            SlimefunApi api,
            Set<SlimefunItemId> obtainable,
            Set<SlimefunItemId> gameplay) {
        if (!obtainable.contains(id)) {
            return false;
        }
        if (api.recipes().byResult(id).isEmpty()) {
            return false;
        }
        if (!gameplay.contains(id) && !api.foods().get(id).isPresent()) {
            return false;
        }
        return api.recipes().byResult(id).stream().anyMatch(r -> recipeMatches(api, r));
    }

    private static boolean recipeMatches(SlimefunApi api, SlimefunRecipe recipe) {
        List<RecipeIngredient> ingredients = recipe.ingredients();
        if (ingredients.size() == 9) {
            List<LogicalItemStack> grid = new ArrayList<>();
            for (RecipeIngredient ing : ingredients) {
                if (ing.isEmptySlot()) {
                    grid.add(LogicalItemStack.EMPTY);
                } else {
                    grid.add(ing.required());
                }
            }
            return RecipeMatcher.matchesShaped(recipe, grid);
        }
        List<LogicalItemStack> offered = ingredients.stream().map(RecipeIngredient::required).toList();
        return RecipeMatcher.matchesShapeless(recipe, offered);
    }

    private static Set<SlimefunItemId> gameplayIds(CoreGameplayBindings bindings, SlimefunApi api) {
        Set<SlimefunItemId> ids = new HashSet<>();
        ids.addAll(bindings.boundMachines());
        ids.addAll(bindings.boundBlocks());
        ids.addAll(bindings.boundItems());
        for (var food : api.foods().all()) {
            ids.add(food.itemId());
        }
        return ids;
    }

    private static Set<SlimefunItemId> upstreamRoster(SlimefunApi api) {
        Set<SlimefunItemId> ids = new HashSet<>();
        Set<String> portOnly = Set.of(
                "electromagnet",
                "copper_plate",
                "iron_plate",
                "gold_plate",
                "barter_drop",
                "interact",
                "mob_drop",
                "multiblock",
                "null");
        for (var entry : api.catalog().entries()) {
            SlimefunItemId id = entry.id();
            if (!"slimefun".equals(id.namespace()) || portOnly.contains(id.path())) {
                continue;
            }
            ids.add(id);
        }
        return ids;
    }

    /** Multiblock placeables with no ItemSetup craft row; obtainable once ECT is reachable (structure materials). */
    private static final List<String> MULTIBLOCK_AFTER_ECT = List.of(
            "makeshift_smeltery",
            "smeltery",
            "grind_stone",
            "ore_crusher",
            "compressor",
            "armor_forge",
            "magic_workbench",
            "pressure_chamber",
            "ore_washer",
            "table_saw",
            "composter",
            "juicer",
            "ancient_altar",
            "ancient_pedestal",
            "automated_panning_machine",
            "industrial_miner",
            "advanced_industrial_miner");

    private static Set<SlimefunItemId> survivalObtainable(SlimefunApi api, Set<SlimefunItemId> roster) {
        Set<SlimefunItemId> have = new HashSet<>();
        for (String vanilla : List.of(
                "minecraft:cobblestone",
                "minecraft:oak_log",
                "minecraft:iron_ingot",
                "minecraft:gold_ingot",
                "minecraft:diamond",
                "minecraft:redstone",
                "minecraft:coal",
                "minecraft:copper_ingot",
                "minecraft:glass",
                "minecraft:obsidian",
                "minecraft:blaze_rod",
                "minecraft:ender_pearl",
                "minecraft:gravel",
                "minecraft:sand",
                "minecraft:flint",
                "minecraft:clay_ball",
                "minecraft:bone",
                "minecraft:gunpowder",
                "minecraft:leather",
                "minecraft:string",
                "minecraft:wheat",
                "minecraft:wheat_seeds",
                "minecraft:carrot",
                "minecraft:potato",
                "minecraft:beetroot",
                "minecraft:melon_slice",
                "minecraft:apple",
                "minecraft:dried_kelp",
                "minecraft:cocoa_beans",
                "minecraft:sweet_berries",
                "minecraft:seagrass",
                "minecraft:sugar_cane",
                "minecraft:water_bucket",
                "minecraft:lava_bucket",
                "minecraft:oak_planks",
                "minecraft:feather",
                "minecraft:ghast_tear",
                "minecraft:fire_charge",
                "minecraft:blaze_powder",
                "minecraft:flint_and_steel",
                "minecraft:ender_eye",
                "minecraft:phantom_membrane",
                "minecraft:salmon",
                "minecraft:cod",
                "minecraft:dirt",
                "minecraft:obsidian",
                "minecraft:stone",
                "minecraft:piston",
                "minecraft:dispenser",
                "minecraft:nether_bricks",
                "minecraft:nether_brick_fence",
                "minecraft:bucket",
                "minecraft:orange_stained_glass",
                "minecraft:glass_pane",
                "minecraft:red_dye",
                "minecraft:cyan_dye",
                "minecraft:yellow_dye",
                "minecraft:magenta_dye",
                "minecraft:white_wool",
                "minecraft:sand",
                "minecraft:hopper",
                "minecraft:anvil",
                "minecraft:bookshelf",
                "minecraft:cauldron",
                "minecraft:stonecutter",
                "minecraft:crafting_table",
                "minecraft:spawner",
                "minecraft:dispenser")) {
            have.addAll(vanillaReachable(api, roster, LogicalItemStack.ofVanilla(vanilla, 64)));
        }
        SlimefunItemId ectRoot = SlimefunItemId.parse("slimefun:enhanced_crafting_table");
        if (roster.contains(ectRoot)) {
            // Multiblock: crafting table over dispenser (vanilla materials in starters).
            have.add(ectRoot);
        }
        for (var geo : api.geo().all()) {
            have.add(geo.itemId());
        }
        for (var ore : api.worldgen().ores()) {
            have.add(ore.oreBlockId());
        }
        for (SlimefunRecipe recipe : api.recipes().recipes()) {
            if (roster.contains(recipe.result()) && onlyVanillaIngredients(recipe)) {
                have.add(recipe.result());
            }
        }
        SlimefunItemId oilPump = SlimefunItemId.parse("slimefun:oil_pump");
        SlimefunItemId oilBucket = SlimefunItemId.parse("slimefun:bucket_of_oil");
        SlimefunItemId ect = SlimefunItemId.parse("slimefun:enhanced_crafting_table");
        boolean changed = true;
        while (changed) {
            changed = false;
            for (SlimefunRecipe recipe : api.recipes().recipes()) {
                if (!roster.contains(recipe.result()) || have.contains(recipe.result())) {
                    continue;
                }
                if (recipe.type().equals(RecipeType.NULL)
                        || recipe.type().id().equals("slimefun:mob_drop")
                        || recipe.type().id().equals("slimefun:interact")
                        || recipe.type().id().equals("slimefun:barter_drop")) {
                    have.add(recipe.result());
                    changed = true;
                    continue;
                }
                if (inputsReachable(recipe, have)) {
                    if (roster.contains(recipe.result())) {
                        have.add(recipe.result());
                        changed = true;
                    }
                }
            }
            if (have.contains(oilPump) && roster.contains(oilBucket) && !have.contains(oilBucket)) {
                have.add(oilBucket);
                changed = true;
            }
            if (have.contains(ect)) {
                for (String path : MULTIBLOCK_AFTER_ECT) {
                    SlimefunItemId mb = SlimefunItemId.parse("slimefun:" + path);
                    if (roster.contains(mb) && !have.contains(mb)) {
                        have.add(mb);
                        changed = true;
                    }
                }
            }
        }
        return have;
    }

    private static Set<SlimefunItemId> vanillaReachable(
            SlimefunApi api, Set<SlimefunItemId> roster, LogicalItemStack starter) {
        Set<SlimefunItemId> found = new HashSet<>();
        Set<SlimefunItemId> seeds = new HashSet<>();
        for (RecipeType type : api.recipes().types()) {
            Optional<SlimefunRecipe> match = api.recipes().findShapeless(type, List.of(starter));
            match.ifPresent(r -> {
                if (roster.contains(r.result())) {
                    found.add(r.result());
                    seeds.add(r.result());
                }
            });
        }
        boolean changed = true;
        while (changed) {
            changed = false;
            for (SlimefunRecipe recipe : api.recipes().recipes()) {
                if (!roster.contains(recipe.result()) || found.contains(recipe.result())) {
                    continue;
                }
                if (inputsReachable(recipe, found)) {
                    found.add(recipe.result());
                    changed = true;
                }
            }
        }
        return found;
    }

    private static String stackIdentity(LogicalItemStack stack) {
        return stack.slimefunId().map(SlimefunItemId::toString).orElse(stack.vanillaItemId().orElse("empty"))
                + "x"
                + stack.count();
    }

    private static boolean onlyVanillaIngredients(SlimefunRecipe recipe) {
        for (RecipeIngredient ingredient : recipe.ingredients()) {
            if (ingredient.isEmptySlot()) {
                continue;
            }
            if (ingredient.slimefunId().isPresent()) {
                return false;
            }
            if (ingredient.required().vanillaItemId().isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private static boolean inputsReachable(SlimefunRecipe recipe, Set<SlimefunItemId> have) {
        Map<SlimefunItemId, Integer> needed = new HashMap<>();
        for (RecipeIngredient ingredient : recipe.ingredients()) {
            if (ingredient.isEmptySlot()) {
                continue;
            }
            Optional<SlimefunItemId> sf = ingredient.slimefunId();
            if (sf.isPresent()) {
                needed.merge(sf.get(), ingredient.count(), Integer::sum);
            } else if (ingredient.required().vanillaItemId().isEmpty()) {
                return false;
            }
        }
        for (var entry : needed.entrySet()) {
            if (!have.contains(entry.getKey())) {
                return false;
            }
        }
        return true;
    }
}