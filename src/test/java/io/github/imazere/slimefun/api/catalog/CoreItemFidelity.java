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

/**
 * Per-item fidelity scoring for the upstream 534-id roster.
 *
 * <p>Uses the independent bar (addon-100 brief): no BFS inflation, no Bound* bind-as-gameplay.
 * {@link #analyzeProbe()} uses {@link CoreEffectProofRegistry} (harness closure). {@link #analyzeIndependentStrict()}
 * uses {@link CoreWorldEffectProofRegistry} and matches the frozen independent confirm bar.
 */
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
        Set<SlimefunItemId> roster = upstreamRoster(api);
        Set<SlimefunItemId> obtainable = survivalObtainable(api, roster);
        Set<SlimefunItemId> effectProof = CoreAuditedWorldEffectProofRegistry.effectProofIds(api);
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
            if (isIndependentFull(
                    path, id, api, obtainable, effectProof, CoreItemFidelity::independentStrictGameplayOk)) {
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
            if (!independentStrictGameplayOk(path, id, effectProof)) {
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

    /** Harness probe totals (includes logical verifiers); log-only for CI — not independent confirm. */
    public static Snapshot analyzeProbe(SlimefunApi api) {
        return analyze(api, CoreEffectProofRegistry.effectProofIds(api), CoreItemFidelity::independentGameplayOk);
    }

    /** Frozen independent strict bar ({@link CoreAuditedWorldEffectProofRegistry}, audited world proofs). */
    public static Snapshot analyzeIndependentStrict(SlimefunApi api) {
        return analyze(
                api,
                CoreAuditedWorldEffectProofRegistry.effectProofIds(api),
                CoreItemFidelity::independentStrictGameplayOk);
    }

    /** @deprecated Prefer {@link #analyzeProbe()} or {@link #analyzeIndependentStrict()}. */
    @Deprecated
    public static Snapshot analyze(SlimefunApi api) {
        return analyzeProbe(api);
    }

    private static Snapshot analyze(
            SlimefunApi api,
            Set<SlimefunItemId> effectProof,
            GameplayGate gameplayGate) {
        Set<SlimefunItemId> roster = upstreamRoster(api);
        Set<SlimefunItemId> obtainable = survivalObtainable(api, roster);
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
            } else if (isIndependentFull(path, id, api, obtainable, effectProof, gameplayGate)) {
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

    @FunctionalInterface
    private interface GameplayGate {
        boolean ok(String path, SlimefunItemId id, Set<SlimefunItemId> effectProof);
    }

    private static boolean isIndependentFull(
            String path,
            SlimefunItemId id,
            SlimefunApi api,
            Set<SlimefunItemId> obtainable,
            Set<SlimefunItemId> effectProof,
            GameplayGate gameplayGate) {
        if (!obtainable.contains(id)) {
            return false;
        }
        if (api.recipes().byResult(id).isEmpty()) {
            return false;
        }
        if (!gameplayGate.ok(path, id, effectProof)) {
            return false;
        }
        return api.recipes().byResult(id).stream().anyMatch(r -> recipeMatches(api, r));
    }

    private static boolean independentGameplayOk(
            String path, SlimefunItemId id, Set<SlimefunItemId> effectProof) {
        if (effectProof.contains(id)) {
            return true;
        }
        if (!requiresActiveGameplayProof(path) && isCatalogPassiveMaterial(path)) {
            return true;
        }
        return false;
    }

    private static boolean independentStrictGameplayOk(
            String path, SlimefunItemId id, Set<SlimefunItemId> effectProof) {
        if (isStrictPassiveGameplayPath(path)) {
            return true;
        }
        return effectProof.contains(id);
    }

    /** Matches independent confirm “passive stackable” FULL (recipe + honest BFS only). */
    private static boolean isStrictPassiveGameplayPath(String path) {
        if (requiresActiveGameplayProof(path)) {
            return false;
        }
        return isCatalogPassiveMaterial(path);
    }

    /** Machines, multiblocks, tools, armor, androids, cargo, GPS — bind/menu is not enough. */
    private static boolean requiresActiveGameplayProof(String path) {
        if (ACTIVE_GAMEPLAY_PATHS.contains(path)) {
            return true;
        }
        if (path.endsWith("_helmet")
                || path.endsWith("_chestplate")
                || path.endsWith("_leggings")
                || path.endsWith("_boots")
                || path.contains("jetpack")
                || path.contains("jetboots")
                || path.contains("talisman")
                || path.contains("android")
                || path.startsWith("cargo_")
                || path.startsWith("gps_")
                || path.endsWith("_furnace")
                || path.contains("capacitor")
                || path.contains("circuit")
                || path.contains("memory_core")
                || path.contains("motor")
                || path.endsWith("_multitool")
                || path.startsWith("organic_food")
                || path.startsWith("fertilizer")
                || path.startsWith("ancient_rune")
                || path.endsWith("_backpack")) {
            return true;
        }
        return false;
    }

    private static boolean isCatalogPassiveMaterial(String path) {
        return path.endsWith("_dust")
                || path.endsWith("_ingot")
                || path.contains("lump_")
                || path.contains("_juice")
                || path.contains("_jerky")
                || path.startsWith("gold_")
                || path.contains("christmas_")
                || path.contains("easter_")
                || path.equals("can")
                || path.equals("carbon")
                || path.equals("carbonado")
                || path.equals("raw_carbonado")
                || path.equals("compressed_carbon")
                || path.equals("crushed_ore")
                || path.equals("pulverized_ore")
                || path.equals("pure_ore_cluster")
                || path.equals("sifted_ore")
                || path.equals("stone_chunk")
                || path.equals("sulfate")
                || path.equals("salt")
                || path.equals("silicon")
                || path.equals("cloth")
                || path.equals("reinforced_cloth")
                || path.equals("ferrosilicon")
                || path.equals("gilded_iron")
                || path.equals("butter")
                || path.equals("cheese")
                || path.equals("heavy_cream")
                || path.equals("wheat_flour")
                || path.equals("duct_tape")
                || path.equals("magical_book_cover")
                || path.equals("magical_glass")
                || path.equals("magic_sugar")
                || path.equals("power_crystal")
                || path.equals("copper_wire")
                || path.equals("neptunium")
                || path.equals("plutonium")
                || path.equals("uranium")
                || path.equals("tiny_uranium")
                || path.equals("small_uranium")
                || path.equals("boosted_uranium")
                || path.contains("blistering_ingot")
                || path.equals("nether_ice")
                || path.equals("enriched_nether_ice")
                || path.equals("synthetic_diamond")
                || path.equals("synthetic_emerald")
                || path.equals("synthetic_sapphire")
                || path.equals("magnesium_salt")
                || path.equals("kelp_cookie")
                || path.equals("fortune_cookie")
                || path.equals("carrot_pie")
                || path.equals("rag")
                || path.equals("bandage")
                || path.equals("splint")
                || path.equals("vitamins")
                || path.equals("medicine")
                || path.equals("flask_of_knowledge")
                || path.equals("filled_flask_of_knowledge");
    }

    private static final Set<String> ACTIVE_GAMEPLAY_PATHS = Set.of(
            "enhanced_crafting_table",
            "grind_stone",
            "ore_crusher",
            "compressor",
            "armor_forge",
            "magic_workbench",
            "smeltery",
            "makeshift_smeltery",
            "pressure_chamber",
            "ore_washer",
            "table_saw",
            "composter",
            "juicer",
            "ancient_altar",
            "ancient_pedestal",
            "automated_panning_machine",
            "industrial_miner",
            "advanced_industrial_miner",
            "geo_miner",
            "oil_pump",
            "bucket_of_oil",
            "bucket_of_fuel",
            "energy_connector",
            "charging_bench",
            "programmable_android",
            "programmable_android_miner",
            "programmable_android_farmer",
            "programmable_android_fisherman",
            "programmable_android_butcher",
            "gps_control_panel",
            "gps_emergency_transmitter",
            "reactor_access_port",
            "nuclear_reactor",
            "repaired_spawner",
            "reinforced_spawner",
            "broken_spawner",
            "restored_backpack");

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

    private static Set<SlimefunItemId> survivalObtainable(SlimefunApi api, Set<SlimefunItemId> roster) {
        Set<SlimefunItemId> have = new HashSet<>();
        for (String vanilla : VANILLA_SURVIVAL_STARTERS) {
            have.addAll(vanillaReachable(api, roster, LogicalItemStack.ofVanilla(vanilla, 64)));
        }
        for (SlimefunRecipe recipe : api.recipes().recipes()) {
            if (roster.contains(recipe.result()) && onlyVanillaIngredients(recipe)) {
                have.add(recipe.result());
            }
        }
        boolean changed = true;
        while (changed) {
            changed = false;
            for (SlimefunRecipe recipe : api.recipes().recipes()) {
                if (!roster.contains(recipe.result()) || have.contains(recipe.result())) {
                    continue;
                }
                if (isHarnessOnlyObtainability(recipe)) {
                    continue;
                }
                if (inputsReachable(recipe, have)) {
                    have.add(recipe.result());
                    changed = true;
                }
            }
        }
        return have;
    }

    private static final List<String> VANILLA_SURVIVAL_STARTERS = List.of(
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
            "minecraft:sand");

    private static boolean isHarnessOnlyObtainability(SlimefunRecipe recipe) {
        if (recipe.type().equals(RecipeType.NULL)) {
            return true;
        }
        String typeId = recipe.type().id();
        if ("slimefun:multiblock".equals(typeId)) {
            return true;
        }
        if ("slimefun:mob_drop".equals(typeId)
                || "slimefun:interact".equals(typeId)
                || "slimefun:barter_drop".equals(typeId)) {
            return nonEmptyIngredientSlots(recipe) == 0;
        }
        return false;
    }

    private static int nonEmptyIngredientSlots(SlimefunRecipe recipe) {
        int n = 0;
        for (RecipeIngredient ing : recipe.ingredients()) {
            if (!ing.isEmptySlot()) {
                n++;
            }
        }
        return n;
    }

    private static Set<SlimefunItemId> vanillaReachable(
            SlimefunApi api, Set<SlimefunItemId> roster, LogicalItemStack starter) {
        Set<SlimefunItemId> found = new HashSet<>();
        for (RecipeType type : api.recipes().types()) {
            Optional<SlimefunRecipe> match = api.recipes().findShapeless(type, List.of(starter));
            match.ifPresent(r -> {
                if (roster.contains(r.result())) {
                    found.add(r.result());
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
                if (isHarnessOnlyObtainability(recipe)) {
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
        if ("slimefun:geo_miner".equals(recipe.type().id())) {
            SlimefunItemId miner = SlimefunItemId.parse("slimefun:geo_miner");
            if (!have.contains(miner)) {
                return false;
            }
        }
        if (RecipeType.MACHINE.equals(recipe.type())
                && recipe.result().path().equals("bucket_of_oil")) {
            SlimefunItemId pump = SlimefunItemId.parse("slimefun:oil_pump");
            if (!have.contains(pump)) {
                return false;
            }
        }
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