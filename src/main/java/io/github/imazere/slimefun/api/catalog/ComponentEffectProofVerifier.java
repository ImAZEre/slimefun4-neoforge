package io.github.imazere.slimefun.api.catalog;

import java.util.HashSet;
import java.util.Set;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.recipe.RecipeIngredient;
import io.github.imazere.slimefun.api.catalog.gameplay.JetBootsSpec;
import io.github.imazere.slimefun.api.catalog.gameplay.JetpackSpec;
import io.github.imazere.slimefun.api.recipe.SlimefunRecipe;

/**
 * Electric components are proven when they are consumed as ingredients in a craft recipe whose
 * result is a machine with verified processing / generator gameplay.
 */
public final class ComponentEffectProofVerifier {
    private ComponentEffectProofVerifier() {}

    public static Set<SlimefunItemId> verified(SlimefunApi api, Set<SlimefunItemId> verifiedMachines) {
        Set<SlimefunItemId> machines = verifiedMachines;
        Set<SlimefunItemId> proven = new HashSet<>();
        Set<SlimefunItemId> products = new HashSet<>(machines);
        products.addAll(CapacitorEffectProofVerifier.verified(api));
        products.addAll(JetpackSpec.all().keySet());
        products.addAll(JetBootsSpec.all().keySet());
        for (SlimefunRecipe recipe : api.recipes().recipes()) {
            if (!products.contains(recipe.result())) {
                continue;
            }
            for (RecipeIngredient ing : recipe.ingredients()) {
                ing.slimefunId().ifPresent(proven::add);
            }
        }
        return proven;
    }
}