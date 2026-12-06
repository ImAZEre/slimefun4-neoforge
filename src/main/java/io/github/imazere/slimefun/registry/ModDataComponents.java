package io.github.imazere.slimefun.registry;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.fluids.SimpleFluidContent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import io.github.imazere.slimefun.Slimefun;

/**
 * Data components for portable fluid items and related UX.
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

    private ModDataComponents() {}
}
