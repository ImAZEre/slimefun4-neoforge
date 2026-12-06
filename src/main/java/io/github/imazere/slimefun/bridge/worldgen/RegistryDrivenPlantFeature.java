package io.github.imazere.slimefun.bridge.worldgen;

import java.util.Optional;
import java.util.Set;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.worldgen.BiomeFilter;
import io.github.imazere.slimefun.api.worldgen.PlantFeatureDefinition;

/**
 * Surface plant placements driven by {@code WorldgenRegistry} plant definitions.
 */
public record RegistryDrivenPlantFeature() implements Feature {
    public static final MapCodec<RegistryDrivenPlantFeature> CODEC =
            MapCodec.unit(RegistryDrivenPlantFeature::new);

    @Override
    public MapCodec<RegistryDrivenPlantFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator chunkGenerator, RandomSource random, BlockPos origin) {
        if (!Slimefun.isLoaded()) {
            return false;
        }
        String dimension = level.getLevel().dimension().identifier().toString();
        boolean placedAny = false;
        for (PlantFeatureDefinition plant : java.util.List.copyOf(Slimefun.api().worldgen().plants())) {
            if (!matchesDimension(plant, dimension)) {
                continue;
            }
            int tries = plant.triesPerChunk();
            for (int i = 0; i < tries; i++) {
                int x = origin.getX() + random.nextInt(16);
                int z = origin.getZ() + random.nextInt(16);
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                BlockPos ground = new BlockPos(x, y - 1, z);
                BlockPos air = ground.above();
                Holder<Biome> biomeHolder = level.getBiome(air);
                String biome = biomeHolder
                        .unwrapKey()
                        .map(key -> key.identifier().toString())
                        .orElse("");
                Set<String> tags = WorldgenBiomeTags.tagsContaining(
                        biomeHolder, WorldgenBiomeTags.tagEntries(plant.biomes()));
                if (!BiomeFilter.matches(plant.biomes(), biome, tags)) {
                    continue;
                }
                if (tryPlace(level, ground, air, plant)) {
                    placedAny = true;
                }
            }
        }
        return placedAny;
    }

    private static boolean tryPlace(
            WorldGenLevel level, BlockPos ground, BlockPos air, PlantFeatureDefinition plant) {
        Optional<BlockState> soil = resolveBlock(plant.soilBlockId());
        Optional<BlockState> plantState = resolveBlock(plant.plantBlockId().toString());
        if (soil.isEmpty() || plantState.isEmpty()) {
            return false;
        }
        if (!level.getBlockState(ground).is(soil.get().getBlock())) {
            return false;
        }
        if (!level.getBlockState(air).isAir()) {
            return false;
        }
        level.setBlock(air, plantState.get(), 2);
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

    private static boolean matchesDimension(PlantFeatureDefinition plant, String dimension) {
        return plant.dimensions().isEmpty() || plant.dimensions().contains(dimension);
    }
}
