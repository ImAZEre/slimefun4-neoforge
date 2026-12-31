package io.github.imazere.slimefun.api.catalog;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.catalog.gameplay.CoreMultiblockBindings;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.multiblock.MatchedMultiblock;
import io.github.imazere.slimefun.api.multiblock.MultiblockDefinition;
import io.github.imazere.slimefun.api.multiblock.MultiblockInteraction;
import io.github.imazere.slimefun.api.multiblock.MultiblockPattern;
import io.github.imazere.slimefun.api.multiblock.RelativeBlockPos;
import io.github.imazere.slimefun.api.multiblock.StructureBlockMatcher;
import io.github.imazere.slimefun.api.multiblock.StructureFacing;
import io.github.imazere.slimefun.api.multiblock.StructureWorldView;
import io.github.imazere.slimefun.api.recipe.RecipeIngredient;
import io.github.imazere.slimefun.api.recipe.RecipeType;
import io.github.imazere.slimefun.api.recipe.SlimefunRecipe;
import io.github.imazere.slimefun.api.world.StaticWorldEnvironmentView;

/**
 * Verifies multiblock processors by painting patterns into an in-memory {@link StructureWorldView}
 * and dispatching the registered {@link io.github.imazere.slimefun.api.multiblock.MultiblockHandler}.
 */
public final class WorldMultiblockEffectProof {
    private static final UUID PLAYER = UUID.fromString("00000000-0000-0000-0000-000000000088");
    private static volatile Set<SlimefunItemId> cached;

    private WorldMultiblockEffectProof() {}

    public static Set<SlimefunItemId> verified(SlimefunApi api) {
        Set<SlimefunItemId> hit = cached;
        if (hit != null) {
            return hit;
        }
        synchronized (WorldMultiblockEffectProof.class) {
            if (cached != null) {
                return cached;
            }
            Set<SlimefunItemId> ids = new HashSet<>();
            CoreMultiblockBindings bindings = CoreMultiblockBindings.register(api);
            int ordinal = 0;
            for (SlimefunItemId multiblockId : bindings.boundIds()) {
                Optional<MultiblockDefinition> definition = api.multiblocks().get(multiblockId);
                if (definition.isEmpty()) {
                    continue;
                }
                RecipeType recipeType = bindings.recipeTypes().get(multiblockId);
                if (recipeType == null) {
                    continue;
                }
                verifyPedestalCraft(api, definition.get(), recipeType, ids, ordinal++);
            }
            cached = Set.copyOf(ids);
            return cached;
        }
    }

    /** Structure blocks for each bound multiblock only (no recipe-ingredient closure). */
    public static Set<SlimefunItemId> verifiedStructureIds(SlimefunApi api) {
        Set<SlimefunItemId> ids = new HashSet<>();
        CoreMultiblockBindings bindings = CoreMultiblockBindings.register(api);
        for (SlimefunItemId multiblockId : bindings.boundIds()) {
            api.multiblocks().get(multiblockId).ifPresent(def -> creditPattern(def, ids));
        }
        return ids;
    }

    private static void verifyPedestalCraft(
            SlimefunApi api,
            MultiblockDefinition definition,
            RecipeType recipeType,
            Set<SlimefunItemId> ids,
            int ordinal) {
        int ox = 12 + (ordinal % 5) * 8;
        int oy = 66;
        int oz = 12 + (ordinal / 5) * 8;
        StaticWorldEnvironmentView backing = new StaticWorldEnvironmentView("minecraft:overworld");
        paintPattern(definition.pattern(), backing, ox, oy, oz, StructureFacing.NORTH);
        StructureWorldView view = (x, y, z) -> backing.blockIdAt(x, y, z);
        String trigger = definition.id().toString();
        Optional<MatchedMultiblock> matched = api.multiblocks().matchAt(view, ox, oy, oz, trigger);
        if (matched.isEmpty()) {
            return;
        }
        creditPattern(definition, ids);
        for (SlimefunRecipe recipe : api.recipes().recipes()) {
            if (!recipe.type().equals(recipeType)) {
                continue;
            }
            for (SlimefunItemId held : distinctSlimefunIngredients(recipe)) {
                int count = recipe.ingredients().stream()
                        .filter(i -> !i.isEmptySlot() && i.slimefunId().filter(held::equals).isPresent())
                        .mapToInt(RecipeIngredient::count)
                        .sum();
                if (count <= 0) {
                    count = 1;
                }
                MultiblockInteraction interaction = new MultiblockInteraction(
                        matched.get(), PLAYER, "proof", true, held, count);
                if (definition.handler().onInteract(interaction)) {
                    ids.add(recipe.result());
                }
            }
        }
    }

    private static void creditPattern(MultiblockDefinition definition, Set<SlimefunItemId> ids) {
        ids.add(definition.id());
        MultiblockPattern pattern = definition.pattern();
        pattern.originMatcher().slimefunId().ifPresent(ids::add);
        for (StructureBlockMatcher matcher : pattern.parts().values()) {
            matcher.slimefunId().ifPresent(ids::add);
        }
    }

    private static List<SlimefunItemId> distinctSlimefunIngredients(SlimefunRecipe recipe) {
        List<SlimefunItemId> held = new ArrayList<>();
        for (RecipeIngredient ing : recipe.ingredients()) {
            if (!ing.isEmptySlot()) {
                ing.slimefunId().ifPresent(id -> {
                    if (!held.contains(id)) {
                        held.add(id);
                    }
                });
            }
        }
        return held;
    }

    private static void paintPattern(
            MultiblockPattern pattern,
            StaticWorldEnvironmentView world,
            int ox,
            int oy,
            int oz,
            StructureFacing facing) {
        world.setBlockId(ox, oy, oz, pattern.originMatcher().slimefunId().map(SlimefunItemId::toString).orElseGet(
                () -> pattern.originMatcher().vanillaBlockId().orElse("minecraft:stone")));
        for (var entry : pattern.parts().entrySet()) {
            RelativeBlockPos rotated = entry.getKey().rotateY(facing);
            int x = ox + rotated.x();
            int y = oy + rotated.y();
            int z = oz + rotated.z();
            var matcher = entry.getValue();
            String blockId = matcher.slimefunId().map(SlimefunItemId::toString).orElseGet(
                    () -> matcher.vanillaBlockId().orElseThrow());
            world.setBlockId(x, y, z, blockId);
        }
    }

    static void clearCacheForTests() {
        cached = null;
    }
}