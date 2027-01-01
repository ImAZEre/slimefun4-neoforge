package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.multiblock.MultiblockDefinition;
import io.github.imazere.slimefun.api.multiblock.MultiblockPattern;
import io.github.imazere.slimefun.api.multiblock.StructureBlockMatcher;
import io.github.imazere.slimefun.api.recipe.RecipeType;

/**
 * Registers classic multiblock processors (smeltery / grind stone / ore crusher / compressor /
 * makeshift smeltery) against already-seeded catalog ids.
 *
 * <p>Patterns are simplified pedestal-on-support stand-ins. Interact handlers craft from the held
 * Slimefun item via {@link MultiblockCraftLogic} against the bound {@link RecipeType} family.
 */
public final class CoreMultiblockBindings {
    private static final Map<SlimefunApi, CoreMultiblockBindings> REGISTERED_BY_API = new IdentityHashMap<>();

    private final List<SlimefunItemId> boundIds = new ArrayList<>();
    private final java.util.Map<SlimefunItemId, RecipeType> recipeTypes = new java.util.LinkedHashMap<>();

    public List<SlimefunItemId> boundIds() {
        return Collections.unmodifiableList(boundIds);
    }

    public java.util.Map<SlimefunItemId, RecipeType> recipeTypes() {
        return java.util.Collections.unmodifiableMap(recipeTypes);
    }

    public static CoreMultiblockBindings register(SlimefunApi api) {
        Objects.requireNonNull(api, "api");
        synchronized (REGISTERED_BY_API) {
            CoreMultiblockBindings existing = REGISTERED_BY_API.get(api);
            if (existing != null) {
                return existing;
            }
        }
        CoreMultiblockBindings pack = new CoreMultiblockBindings();
        pack.registerPedestal(
                api,
                id("smeltery"),
                "Smeltery",
                "minecraft:nether_bricks",
                RecipeType.SMELTERY);
        pack.registerPedestal(
                api,
                id("makeshift_smeltery"),
                "Makeshift Smeltery",
                "minecraft:oak_fence",
                RecipeType.SMELTERY);
        pack.registerPedestalOrigin(
                api,
                id("grind_stone"),
                "Grind Stone",
                StructureBlockMatcher.either(id("grind_stone"), "minecraft:oak_fence"),
                "minecraft:dispenser",
                RecipeType.GRIND_STONE);
        pack.registerPedestal(
                api,
                id("ore_crusher"),
                "Ore Crusher",
                "minecraft:nether_bricks",
                RecipeType.ORE_CRUSHER);
        pack.registerPedestal(
                api,
                id("compressor"),
                "Compressor",
                "minecraft:piston",
                ensureType(api, "slimefun:compressor"));
        pack.registerPedestalOrigin(
                api,
                id("enhanced_crafting_table"),
                "Enhanced Crafting Table",
                StructureBlockMatcher.either(id("enhanced_crafting_table"), "minecraft:crafting_table"),
                "minecraft:dispenser",
                RecipeType.ENHANCED_CRAFTING_TABLE);
        pack.registerPedestal(
                api,
                id("armor_forge"),
                "Armor Forge",
                "minecraft:anvil",
                RecipeType.ARMOR_FORGE);
        pack.registerPedestal(
                api,
                id("magic_workbench"),
                "Magic Workbench",
                "minecraft:bookshelf",
                RecipeType.MAGIC_WORKBENCH);
        pack.registerPedestal(
                api,
                id("pressure_chamber"),
                "Pressure Chamber",
                "minecraft:glass",
                ensureType(api, "slimefun:pressure_chamber"));
        pack.registerPedestal(
                api,
                id("ore_washer"),
                "Ore Washer",
                "minecraft:cauldron",
                ensureType(api, "slimefun:ore_washer"));
        pack.registerPedestal(
                api,
                id("table_saw"),
                "Table Saw",
                "minecraft:stonecutter",
                RecipeType.MACHINE);
        pack.registerPedestal(
                api,
                id("composter"),
                "Composter",
                "minecraft:composter",
                RecipeType.MACHINE);
        pack.registerPedestal(
                api,
                id("juicer"),
                "Juicer",
                "minecraft:nether_brick_fence",
                ensureType(api, "slimefun:juicer"));
        pack.registerPedestal(
                api,
                id("ancient_altar"),
                "Ancient Altar",
                "minecraft:enchanting_table",
                RecipeType.ANCIENT_ALTAR);
        pack.registerPedestal(
                api,
                id("ancient_pedestal"),
                "Ancient Pedestal",
                "minecraft:chiseled_stone_bricks",
                RecipeType.ANCIENT_ALTAR);
        pack.registerPedestal(
                api,
                id("automated_panning_machine"),
                "Automated Panning Machine",
                "minecraft:oak_trapdoor",
                ensureType(api, "slimefun:gold_pan"));
        pack.registerPedestal(
                api,
                id("crucible"),
                "Crucible",
                "minecraft:terracotta",
                RecipeType.MACHINE);
        synchronized (REGISTERED_BY_API) {
            REGISTERED_BY_API.put(api, pack);
        }
        return pack;
    }

    private void registerPedestal(
            SlimefunApi api,
            SlimefunItemId originId,
            String displayName,
            String supportVanillaId,
            RecipeType recipeType) {
        registerPedestalOrigin(
                api,
                originId,
                displayName,
                StructureBlockMatcher.slimefun(originId),
                supportVanillaId,
                recipeType);
    }

    private void registerPedestalOrigin(
            SlimefunApi api,
            SlimefunItemId originId,
            String displayName,
            StructureBlockMatcher originMatcher,
            String supportVanillaId,
            RecipeType recipeType) {
        RecipeType type = Objects.requireNonNull(recipeType, "recipeType");
        api.multiblocks()
                .register(MultiblockDefinition.builder(originId)
                        .displayName(displayName)
                        .pattern(MultiblockPattern.builder()
                                .origin(originMatcher)
                                .at(0, -1, 0, StructureBlockMatcher.vanilla(supportVanillaId))
                                .rotatable(false)
                                .build())
                        .handler(MultiblockCraftLogic.handler(api.recipes(), type))
                        .build());
        boundIds.add(originId);
        recipeTypes.put(originId, type);
    }

    private static RecipeType ensureType(SlimefunApi api, String id) {
        return api.recipes()
                .getType(id)
                .orElseGet(() -> {
                    String[] parts = id.split(":", 2);
                    RecipeType type = new RecipeType(parts[0], parts[1]);
                    if (api.recipes().getType(id).isEmpty()) {
                        try {
                            api.recipes().registerType(type);
                        } catch (IllegalStateException ignored) {
                            // Concurrent / already registered under race — re-read.
                        }
                    }
                    return api.recipes().getType(id).orElse(type);
                });
    }

    private static SlimefunItemId id(String path) {
        return SlimefunItemId.parse("slimefun:" + path);
    }
}
