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
