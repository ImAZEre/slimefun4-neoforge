package io.github.imazere.slimefun.registry;

import java.util.function.Supplier;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.bridge.worldgen.RegistryDrivenOreFeature;
import io.github.imazere.slimefun.bridge.worldgen.RegistryDrivenPlantFeature;
import io.github.imazere.slimefun.bridge.worldgen.RegistryDrivenStructureFeature;

/**
 * Registers custom {@link Feature} codecs used by datapack configured features.
 */
public final class ModFeatureTypes {
    public static final DeferredRegister<MapCodec<? extends Feature>> FEATURE_TYPES =
            DeferredRegister.create(Registries.FEATURE_TYPE, Slimefun.MOD_ID);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<RegistryDrivenOreFeature>>
            REGISTRY_ORES = FEATURE_TYPES.register("registry_ores", () -> RegistryDrivenOreFeature.CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<RegistryDrivenPlantFeature>>
            REGISTRY_PLANTS =
                    FEATURE_TYPES.register("registry_plants", () -> RegistryDrivenPlantFeature.CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<RegistryDrivenStructureFeature>>
            REGISTRY_STRUCTURES =
                    FEATURE_TYPES.register(
                            "registry_structures", () -> RegistryDrivenStructureFeature.CODEC);

    private ModFeatureTypes() {}

    /** Touch holders so the class initializes under Graal/IDE analysis. */
    public static Supplier<?>[] holders() {
        return new Supplier<?>[] {REGISTRY_ORES, REGISTRY_PLANTS, REGISTRY_STRUCTURES};
    }
}
