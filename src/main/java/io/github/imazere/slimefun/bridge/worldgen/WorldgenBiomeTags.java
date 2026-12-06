package io.github.imazere.slimefun.bridge.worldgen;

import java.util.LinkedHashSet;
import java.util.Set;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;

/**
 * Resolves biome tag membership for {@link io.github.imazere.slimefun.api.worldgen.BiomeFilter}.
 */
final class WorldgenBiomeTags {
    private WorldgenBiomeTags() {}

    static Set<String> tagsContaining(Holder<Biome> biome, Set<String> requestedTags) {
        if (requestedTags.isEmpty()) {
            return Set.of();
        }
        Set<String> matched = new LinkedHashSet<>();
        for (String entry : requestedTags) {
            if (!entry.startsWith("#") || entry.length() < 2) {
                continue;
            }
            try {
                Identifier id = Identifier.parse(entry.substring(1));
                TagKey<Biome> tag = TagKey.create(Registries.BIOME, id);
                if (biome.is(tag)) {
                    matched.add(entry);
                }
            } catch (RuntimeException ignored) {
                // Malformed tag id — skip.
            }
        }
        return matched;
    }

    static Set<String> tagEntries(Set<String> biomes) {
        Set<String> tags = new LinkedHashSet<>();
        for (String entry : biomes) {
            if (entry.startsWith("#")) {
                tags.add(entry);
            }
        }
        return tags;
    }
}
