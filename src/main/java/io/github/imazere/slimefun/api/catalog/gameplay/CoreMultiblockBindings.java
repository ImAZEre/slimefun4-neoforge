package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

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
 * <p>Patterns are simplified pedestal-on-dispenser stand-ins; recipe families reuse
 * {@link RecipeType#SMELTERY} / {@link RecipeType#GRIND_STONE} / compressor hooks from feature seeds.
 */
public final class CoreMultiblockBindings {
    private final List<SlimefunItemId> boundIds = new ArrayList<>();

    public List<SlimefunItemId> boundIds() {
        return Collections.unmodifiableList(boundIds);
    }

    public static CoreMultiblockBindings register(SlimefunApi api) {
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
        pack.registerPedestal(
                api,
                id("grind_stone"),
                "Grind Stone",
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
                new RecipeType("slimefun", "compressor"));
        pack.registerPedestal(
                api,
                id("enhanced_crafting_table"),
                "Enhanced Crafting Table",
                "minecraft:crafting_table",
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
                new RecipeType("slimefun", "pressure_chamber"));
        pack.registerPedestal(
                api,
                id("ore_washer"),
                "Ore Washer",
                "minecraft:cauldron",
                new RecipeType("slimefun", "ore_washer"));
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
                new RecipeType("slimefun", "juicer"));
        pack.registerPedestal(
                api,
                id("ancient_altar"),
                "Ancient Altar",
                "minecraft:enchanting_table",
                RecipeType.ANCIENT_ALTAR);
        pack.registerPedestal(
                api,
                id("automated_panning_machine"),
                "Automated Panning Machine",
                "minecraft:oak_trapdoor",
                new RecipeType("slimefun", "gold_pan"));
        pack.registerPedestal(
                api,
                id("crucible"),
                "Crucible",
                "minecraft:terracotta",
                RecipeType.MACHINE);
        return pack;
    }

    private void registerPedestal(
            SlimefunApi api,
            SlimefunItemId originId,
            String displayName,
            String supportVanillaId,
            RecipeType recipeType) {
        api.multiblocks()
                .register(MultiblockDefinition.builder(originId)
                        .displayName(displayName)
                        .pattern(MultiblockPattern.builder()
                                .origin(StructureBlockMatcher.slimefun(originId))
                                .at(0, -1, 0, StructureBlockMatcher.vanilla(supportVanillaId))
                                .rotatable(false)
                                .build())
                        .handler(interaction -> {
                            // Recipe-family marker: processors consume via RecipeType registries.
                            return recipeType != null;
                        })
                        .build());
        boundIds.add(originId);
    }

    private static SlimefunItemId id(String path) {
        return SlimefunItemId.parse("slimefun:" + path);
    }
}
