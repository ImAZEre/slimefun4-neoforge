package io.github.imazere.slimefun.bridge.worldgen;

import java.util.Optional;
import java.util.Set;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.worldgen.BiomeFilter;
import io.github.imazere.slimefun.api.worldgen.StructureFeatureDefinition;

/**
 * Places registered {@link StructureFeatureDefinition}s: structure templates when available,
 * otherwise a single {@code placeBlock} marker. Rarity is {@code 1 / rarityWeight} per chunk try.
 */
public record RegistryDrivenStructureFeature() implements Feature {
    public static final MapCodec<RegistryDrivenStructureFeature> CODEC =
            MapCodec.unit(RegistryDrivenStructureFeature::new);

    @Override
    public MapCodec<RegistryDrivenStructureFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator chunkGenerator, RandomSource random, BlockPos origin) {
        if (!Slimefun.isLoaded()) {
            return false;
        }
        String dimension = level.getLevel().dimension().identifier().toString();
        Holder<Biome> biomeHolder = level.getBiome(origin);
        String biome = biomeHolder
                .unwrapKey()
                .map(key -> key.identifier().toString())
                .orElse("");
        boolean placedAny = false;
        for (StructureFeatureDefinition structure :
                java.util.List.copyOf(Slimefun.api().worldgen().structures())) {
            if (!matchesDimension(structure, dimension)) {
                continue;
            }
            Set<String> tags = WorldgenBiomeTags.tagsContaining(
                    biomeHolder, WorldgenBiomeTags.tagEntries(structure.biomes()));
            if (!BiomeFilter.matches(structure.biomes(), biome, tags)) {
                continue;
            }
            if (random.nextInt(structure.rarityWeight()) != 0) {
                continue;
            }
            int x = origin.getX() + random.nextInt(16);
            int z = origin.getZ() + random.nextInt(16);
            int y = Mth.randomBetweenInclusive(random, structure.minY(), structure.maxY());
            BlockPos pos = new BlockPos(x, y, z);
            if (tryPlaceTemplate(level, random, pos, structure) || tryPlaceMarker(level, pos, structure)) {
                placedAny = true;
            }
        }
        return placedAny;
    }

    private static boolean tryPlaceTemplate(
            WorldGenLevel level, RandomSource random, BlockPos pos, StructureFeatureDefinition structure) {
        if (!(level.getLevel() instanceof ServerLevel serverLevel)) {
            return false;
        }
        Identifier schematic;
        try {
            schematic = Identifier.parse(structure.schematicId());
        } catch (RuntimeException ex) {
            return false;
        }
        StructureTemplateManager manager = serverLevel.getServer().getStructureTemplateManager();
        Optional<StructureTemplate> template = manager.get(schematic);
        if (template.isEmpty()) {
            return false;
        }
        StructurePlaceSettings settings = new StructurePlaceSettings()
                .setRotation(Rotation.getRandom(random))
                .setIgnoreEntities(true);
        return template.get().placeInWorld(level, pos, pos, settings, random, 2);
    }

    private static boolean tryPlaceMarker(
            WorldGenLevel level, BlockPos pos, StructureFeatureDefinition structure) {
        Optional<String> blockId = structure.placeBlockId();
        if (blockId.isEmpty()) {
            return false;
        }
        Optional<BlockState> state = resolveBlock(blockId.get());
        if (state.isEmpty()) {
            return false;
        }
        if (!level.getBlockState(pos).isAir() && !level.getBlockState(pos).canBeReplaced()) {
            return false;
        }
        level.setBlock(pos, state.get(), 2);
        return true;
    }

    private static Optional<BlockState> resolveBlock(String id) {
        try {
            Identifier key = Identifier.parse(id);
            Block block = BuiltInRegistries.BLOCK.getValue(key);
            if (block == null || block == Blocks.AIR) {
                return Optional.empty();
            }
            return Optional.of(block.defaultBlockState());
        } catch (RuntimeException ex) {
            return Optional.empty();
        }
    }

    private static boolean matchesDimension(StructureFeatureDefinition structure, String dimension) {
        return structure.dimensions().isEmpty() || structure.dimensions().contains(dimension);
    }
}
