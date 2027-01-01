package io.github.imazere.slimefun.registry;

import com.mojang.serialization.Codec;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.fluids.SimpleFluidContent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import io.github.imazere.slimefun.Slimefun;

/**
 * Data components for portable fluid items, jetpack charge, backpack ids, and related UX.
 */
public final class ModDataComponents {
    public static final DeferredRegister.DataComponents DATA_COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Slimefun.MOD_ID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SimpleFluidContent>>
            PORTABLE_FLUID =
                    DATA_COMPONENTS.registerComponentType(
                            "portable_fluid",
                            builder -> builder
                                    .persistent(SimpleFluidContent.CODEC)
                                    .networkSynchronized(SimpleFluidContent.STREAM_CODEC));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Float>> ITEM_CHARGE =
            DATA_COMPONENTS.registerComponentType(
                    "item_charge",
                    builder -> builder
                            .persistent(Codec.FLOAT)
                            .networkSynchronized(ByteBufCodecs.FLOAT));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> BACKPACK_ID =
            DATA_COMPONENTS.registerComponentType(
                    "backpack_id",
                    builder -> builder
                            .persistent(Codec.STRING)
                            .networkSynchronized(ByteBufCodecs.STRING_UTF8));

    /** Guide book mode token: {@code survival} or {@code cheat}. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> GUIDE_MODE =
            DATA_COMPONENTS.registerComponentType(
                    "guide_mode",
                    builder -> builder
                            .persistent(Codec.STRING)
                            .networkSynchronized(ByteBufCodecs.STRING_UTF8));

    /** Multi-tool mode token: {@code PICKAXE}/{@code AXE}/{@code SHOVEL}/{@code SHEARS}/{@code HOE}. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> MULTI_TOOL_MODE =
            DATA_COMPONENTS.registerComponentType(
                    "multi_tool_mode",
                    builder -> builder
                            .persistent(Codec.STRING)
                            .networkSynchronized(ByteBufCodecs.STRING_UTF8));

    /** Applied by {@link io.github.imazere.slimefun.bridge.gadget.RuneGameEvents} ancient soulbound rune. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> RUNE_SOULBOUND =
            DATA_COMPONENTS.registerComponentType(
                    "rune_soulbound",
                    builder -> builder
                            .persistent(Codec.BOOL)
                            .networkSynchronized(ByteBufCodecs.BOOL));

    /** Entity type id for {@code broken_spawner} items (from containment pick). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> BROKEN_SPAWNER_ENTITY =
            DATA_COMPONENTS.registerComponentType(
                    "broken_spawner_entity",
                    builder -> builder
                            .persistent(Codec.STRING)
                            .networkSynchronized(ByteBufCodecs.STRING_UTF8));

    /** Owner UUID for {@code tome_of_knowledge_sharing} after first use. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> TOME_OWNER =
            DATA_COMPONENTS.registerComponentType(
                    "tome_owner",
                    builder -> builder
                            .persistent(Codec.STRING)
                            .networkSynchronized(ByteBufCodecs.STRING_UTF8));

    /** Remaining uses for limited gadgets (e.g. storm staff). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> LIMITED_USES =
            DATA_COMPONENTS.registerComponentType(
                    "limited_uses",
                    builder -> builder
                            .persistent(Codec.INT)
                            .networkSynchronized(ByteBufCodecs.INT));

    private ModDataComponents() {}
}
