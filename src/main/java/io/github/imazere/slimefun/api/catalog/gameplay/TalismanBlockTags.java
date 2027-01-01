package io.github.imazere.slimefun.api.catalog.gameplay;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

/** Upstream Slimefun tag json under {@code data/slimefun/tags/block/}. */
public final class TalismanBlockTags {
    public static final TagKey<Block> MINER_TRIGGERS =
            TagKey.create(Registries.BLOCK, Identifier.parse("slimefun:miner_talisman_triggers"));
    public static final TagKey<Block> FARMER_TRIGGERS =
            TagKey.create(Registries.BLOCK, Identifier.parse("slimefun:farmer_talisman_triggers"));
    public static final TagKey<Block> CAVEMAN_TRIGGERS =
            TagKey.create(Registries.BLOCK, Identifier.parse("slimefun:caveman_talisman_triggers"));

    private TalismanBlockTags() {}
}