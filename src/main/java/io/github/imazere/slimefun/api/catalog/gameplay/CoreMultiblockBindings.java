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
 * Registers classic multiblock processors against already-seeded catalog ids.
 *
 * <p>Patterns follow original Slimefun dispenser placement: most crafting stations click a block
 * above an upward dispenser; ore washer and pressure chamber read a dispenser above the pedestal;
 * magic workbench uses a side dispenser; table saw and automated panning have no dispenser.
 */
public final class CoreMultiblockBindings {
    private static final Map<SlimefunApi, CoreMultiblockBindings> REGISTERED_BY_API = new IdentityHashMap<>();
    private static final StructureBlockMatcher DISPENSER = StructureBlockMatcher.vanilla("minecraft:dispenser");
    private static final StructureBlockMatcher CAULDRON = StructureBlockMatcher.vanilla("minecraft:cauldron");
    private static final StructureBlockMatcher GLASS = StructureBlockMatcher.vanilla("minecraft:glass");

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
        pack.registerUpwardDispenser(
                api,
                id("smeltery"),
                "Smeltery",
                StructureBlockMatcher.either(id("smeltery"), "minecraft:nether_bricks"),
                RecipeType.SMELTERY);
        pack.registerMakeshiftSmeltery(api);
        pack.registerUpwardDispenser(
                api,
                id("grind_stone"),
                "Grind Stone",
                StructureBlockMatcher.either(id("grind_stone"), "minecraft:oak_fence"),
                RecipeType.GRIND_STONE);
        pack.registerUpwardDispenser(
                api,
                id("ore_crusher"),
                "Ore Crusher",
                StructureBlockMatcher.either(id("ore_crusher"), "minecraft:oak_fence"),
                RecipeType.ORE_CRUSHER);
        pack.registerUpwardDispenser(
                api,
                id("compressor"),
                "Compressor",
                StructureBlockMatcher.either(id("compressor"), "minecraft:oak_fence"),
                ensureType(api, "slimefun:compressor"));
        pack.registerUpwardDispenser(
                api,
                id("enhanced_crafting_table"),
                "Enhanced Crafting Table",
                StructureBlockMatcher.either(id("enhanced_crafting_table"), "minecraft:crafting_table"),
                RecipeType.ENHANCED_CRAFTING_TABLE);
        pack.registerUpwardDispenser(
                api,
                id("armor_forge"),
                "Armor Forge",
                StructureBlockMatcher.either(id("armor_forge"), "minecraft:anvil"),
                RecipeType.ARMOR_FORGE);
        pack.registerMagicWorkbench(api);
        pack.registerPressureChamber(api);
        pack.registerOreWasher(api);
        pack.registerJuicer(api);
        pack.registerTableSaw(api);
        pack.registerAutomatedPanning(api);
        pack.registerUpwardDispenser(
                api,
                id("composter"),
                "Composter",
                StructureBlockMatcher.either(id("composter"), "minecraft:composter"),
                RecipeType.MACHINE);
        pack.registerUpwardDispenser(
                api,
                id("ancient_altar"),
                "Ancient Altar",
                StructureBlockMatcher.either(id("ancient_altar"), "minecraft:enchanting_table"),
                RecipeType.ANCIENT_ALTAR);
        pack.registerUpwardDispenser(
                api,
                id("ancient_pedestal"),
                "Ancient Pedestal",
                StructureBlockMatcher.either(id("ancient_pedestal"), "minecraft:chiseled_stone_bricks"),
                RecipeType.ANCIENT_ALTAR);
        pack.registerUpwardDispenser(
                api,
                id("crucible"),
                "Crucible",
                StructureBlockMatcher.either(id("crucible"), "minecraft:terracotta"),
                RecipeType.MACHINE);
        synchronized (REGISTERED_BY_API) {
            REGISTERED_BY_API.put(api, pack);
        }
        return pack;
    }

    private void registerMakeshiftSmeltery(SlimefunApi api) {
        SlimefunItemId originId = id("makeshift_smeltery");
        api.multiblocks()
                .register(MultiblockDefinition.builder(originId)
                        .displayName("Makeshift Smeltery")
                        .pattern(MultiblockPattern.builder()
                                .origin(StructureBlockMatcher.either(originId, "minecraft:oak_fence"))
                                .at(0, -1, 0, DISPENSER)
                                .rotatable(false)
                                .build())
                        .handler(MultiblockCraftLogic.makeshiftSmelteryHandler(api.recipes()))
                        .containerAt(0, -1, 0)
                        .build());
        boundIds.add(originId);
        recipeTypes.put(originId, RecipeType.SMELTERY);
    }

    private void registerMagicWorkbench(SlimefunApi api) {
        SlimefunItemId originId = id("magic_workbench");
        api.multiblocks()
                .register(MultiblockDefinition.builder(originId)
                        .displayName("Magic Workbench")
                        .pattern(MultiblockPattern.builder()
                                .origin(StructureBlockMatcher.either(originId, "minecraft:bookshelf"))
                                .at(-1, 0, 0, StructureBlockMatcher.vanilla("minecraft:crafting_table"))
                                .at(1, 0, 0, DISPENSER)
                                .rotatable(true)
                                .build())
                        .handler(MultiblockCraftLogic.handler(api.recipes(), RecipeType.MAGIC_WORKBENCH))
                        .containerAt(1, 0, 0)
                        .build());
        boundIds.add(originId);
        recipeTypes.put(originId, RecipeType.MAGIC_WORKBENCH);
    }

    private void registerPressureChamber(SlimefunApi api) {
        SlimefunItemId originId = id("pressure_chamber");
        RecipeType type = ensureType(api, "slimefun:pressure_chamber");
        api.multiblocks()
                .register(MultiblockDefinition.builder(originId)
                        .displayName("Pressure Chamber")
                        .pattern(MultiblockPattern.builder()
                                .origin(StructureBlockMatcher.either(originId, "minecraft:cauldron"))
                                .at(0, 2, 0, DISPENSER)
                                .rotatable(false)
                                .build())
                        .handler(MultiblockCraftLogic.handler(api.recipes(), type))
                        .containerAt(0, 2, 0)
                        .build());
        boundIds.add(originId);
        recipeTypes.put(originId, type);
    }

    private void registerOreWasher(SlimefunApi api) {
        SlimefunItemId originId = id("ore_washer");
        RecipeType type = ensureType(api, "slimefun:ore_washer");
        api.multiblocks()
                .register(MultiblockDefinition.builder(originId)
                        .displayName("Ore Washer")
                        .pattern(MultiblockPattern.builder()
                                .origin(StructureBlockMatcher.either(originId, "minecraft:oak_fence"))
                                .at(0, 1, 0, DISPENSER)
                                .at(0, -1, 0, CAULDRON)
                                .rotatable(false)
                                .build())
                        .handler(MultiblockCraftLogic.handler(api.recipes(), type))
                        .containerAt(0, 1, 0)
                        .build());
        boundIds.add(originId);
        recipeTypes.put(originId, type);
    }

    private void registerJuicer(SlimefunApi api) {
        SlimefunItemId originId = id("juicer");
        RecipeType type = ensureType(api, "slimefun:juicer");
        api.multiblocks()
                .register(MultiblockDefinition.builder(originId)
                        .displayName("Juicer")
                        .pattern(MultiblockPattern.builder()
                                .origin(StructureBlockMatcher.either(originId, "minecraft:nether_brick_fence"))
                                .at(0, 1, 0, GLASS)
                                .at(0, -1, 0, DISPENSER)
                                .rotatable(false)
                                .build())
                        .handler(MultiblockCraftLogic.handler(api.recipes(), type))
                        .containerAt(0, -1, 0)
                        .build());
        boundIds.add(originId);
        recipeTypes.put(originId, type);
    }

    private void registerTableSaw(SlimefunApi api) {
        SlimefunItemId originId = id("table_saw");
        api.multiblocks()
                .register(MultiblockDefinition.builder(originId)
                        .displayName("Table Saw")
                        .pattern(MultiblockPattern.builder()
                                .origin(StructureBlockMatcher.either(originId, "minecraft:stonecutter"))
                                .rotatable(false)
                                .build())
                        .handler(MultiblockCraftLogic.tableSawHandler())
                        .withoutContainer()
                        .build());
        boundIds.add(originId);
        recipeTypes.put(originId, RecipeType.MACHINE);
    }

    private void registerAutomatedPanning(SlimefunApi api) {
        SlimefunItemId originId = id("automated_panning_machine");
        RecipeType type = ensureType(api, "slimefun:gold_pan");
        api.multiblocks()
                .register(MultiblockDefinition.builder(originId)
                        .displayName("Automated Panning Machine")
                        .pattern(MultiblockPattern.builder()
                                .origin(StructureBlockMatcher.either(originId, "minecraft:oak_trapdoor"))
                                .at(0, -1, 0, CAULDRON)
                                .rotatable(false)
                                .build())
                        .handler(MultiblockCraftLogic.handler(api.recipes(), type))
                        .withoutContainer()
                        .build());
        boundIds.add(originId);
        recipeTypes.put(originId, type);
    }

    private void registerUpwardDispenser(
            SlimefunApi api,
            SlimefunItemId originId,
            String displayName,
            StructureBlockMatcher originMatcher,
            RecipeType recipeType) {
        api.multiblocks()
                .register(MultiblockDefinition.builder(originId)
                        .displayName(displayName)
                        .pattern(MultiblockPattern.builder()
                                .origin(originMatcher)
                                .at(0, -1, 0, DISPENSER)
                                .rotatable(false)
                                .build())
                        .handler(MultiblockCraftLogic.handler(api.recipes(), recipeType))
                        .containerAt(0, -1, 0)
                        .build());
        boundIds.add(originId);
        recipeTypes.put(originId, recipeType);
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