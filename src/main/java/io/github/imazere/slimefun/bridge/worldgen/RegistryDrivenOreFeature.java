package io.github.imazere.slimefun.bridge.worldgen;

import java.util.Optional;
import java.util.Set;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.worldgen.BiomeFilter;
import io.github.imazere.slimefun.api.worldgen.OreFeatureDefinition;

/**
 * Places veins for every matching {@link OreFeatureDefinition} in {@code WorldgenRegistry}.
 */
public record RegistryDrivenOreFeature() implements Feature {
    public static final MapCodec<RegistryDrivenOreFeature> CODEC = MapCodec.unit(RegistryDrivenOreFeature::new);

    @Override
    public MapCodec<RegistryDrivenOreFeature> codec() {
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
        for (OreFeatureDefinition ore : LinkedCopy.ores()) {
            if (!matchesDimension(ore, dimension)) {
                continue;
            }
            Set<String> tags =
                    WorldgenBiomeTags.tagsContaining(biomeHolder, WorldgenBiomeTags.tagEntries(ore.biomes()));
            if (!BiomeFilter.matches(ore.biomes(), biome, tags)) {
                continue;
            }
            int count = ore.countPerChunk();
            for (int i = 0; i < count; i++) {
                int x = origin.getX() + random.nextInt(16);
                int z = origin.getZ() + random.nextInt(16);
                int y = Mth.randomBetweenInclusive(random, ore.minY(), ore.maxY());
                BlockPos pos = new BlockPos(x, y, z);
                if (placeVein(level, random, pos, ore)) {
                    placedAny = true;
                }
            }
        }
        return placedAny;
    }

    private static boolean placeVein(
            WorldGenLevel level, RandomSource random, BlockPos origin, OreFeatureDefinition ore) {
        Optional<BlockState> oreState = resolveBlock(ore.oreBlockId().toString());
        Optional<BlockState> replace = resolveBlock(ore.replaceBlockId());
        if (oreState.isEmpty() || replace.isEmpty()) {
            return false;
        }
        boolean placed = false;
        int size = Math.max(1, ore.veinSize());
        for (int i = 0; i < size; i++) {
            BlockPos pos = origin.offset(
                    random.nextInt(3) - 1, random.nextInt(3) - 1, random.nextInt(3) - 1);
            BlockState current = level.getBlockState(pos);
            if (current.is(replace.get().getBlock())) {
                level.setBlock(pos, oreState.get(), 2);
                placed = true;
            }
        }
        return placed;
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

    private static boolean matchesDimension(OreFeatureDefinition ore, String dimension) {
        return ore.dimensions().isEmpty() || ore.dimensions().contains(dimension);
    }

    /** Avoid ConcurrentModification if registry mutates mid-gen. */
    private static final class LinkedCopy {
        private LinkedCopy() {}

        static java.util.List<OreFeatureDefinition> ores() {
            return java.util.List.copyOf(Slimefun.api().worldgen().ores());
        }
    }
}
