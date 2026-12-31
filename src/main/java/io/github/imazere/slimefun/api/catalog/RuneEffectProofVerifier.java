package io.github.imazere.slimefun.api.catalog;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.catalog.gameplay.MultiblockCraftLogic;
import io.github.imazere.slimefun.api.catalog.gameplay.RuneItemBindings;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.recipe.RecipeIngredient;
import io.github.imazere.slimefun.api.recipe.RecipeType;
import io.github.imazere.slimefun.api.recipe.SlimefunRecipe;

/** Ancient altar rune products + blank rune used in altar crafts (upstream elemental runes). */
public final class RuneEffectProofVerifier {
    private RuneEffectProofVerifier() {}

    public static Set<SlimefunItemId> verified(SlimefunApi api) {
        RuneItemBindings.register(api);
        Set<SlimefunItemId> proven = new HashSet<>();
        for (SlimefunRecipe recipe : api.recipes().recipes()) {
            if (!recipe.type().equals(RecipeType.ANCIENT_ALTAR)
                    && !recipe.type().equals(RecipeType.MAGIC_WORKBENCH)) {
                continue;
            }
            List<LogicalItemStack> offered = new ArrayList<>();
            for (RecipeIngredient ing : recipe.ingredients()) {
                if (!ing.isEmptySlot()) {
                    offered.add(ing.required());
                }
            }
            if (offered.isEmpty()) {
                continue;
            }
            boolean crafts = offered.size() == 1
                    ? offered.get(0).slimefunId()
                            .flatMap(id -> MultiblockCraftLogic.craftFromHeld(
                                    api.recipes(),
                                    recipe.type(),
                                    id,
                                    offered.get(0).count()))
                            .isPresent()
                    : MultiblockCraftLogic.craftFromOffered(api.recipes(), recipe.type(), offered)
                            .isPresent();
            if (!crafts) {
                continue;
            }
            proven.add(recipe.result());
            for (RecipeIngredient ing : recipe.ingredients()) {
                ing.slimefunId().ifPresent(proven::add);
            }
        }
        return proven;
    }
}