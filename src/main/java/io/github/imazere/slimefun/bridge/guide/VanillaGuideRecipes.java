package io.github.imazere.slimefun.bridge.guide;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;

import org.jspecify.annotations.Nullable;

import io.github.imazere.slimefun.api.recipe.RecipeIngredient;

/**
 * Looks up vanilla crafting recipes for guide display when no Slimefun recipe exists.
 */
public final class VanillaGuideRecipes {
    /**
     * Nine crafting grid slots (row-major); null = empty cell.
     */
    public record VanillaRecipeView(List<@Nullable RecipeIngredient> grid, ItemStack result) {}

    private VanillaGuideRecipes() {}

    public static List<VanillaRecipeView> findCrafting(ServerLevel level, ItemStack resultHint) {
        if (resultHint.isEmpty() || level.getServer() == null) {
            return List.of();
        }
        Item want = resultHint.getItem();
        RecipeManager recipes = level.getServer().getRecipeManager();
        List<VanillaRecipeView> out = new ArrayList<>();
        CraftingInput emptyInput =
                CraftingInput.of(3, 3, Collections.nCopies(9, ItemStack.EMPTY));
        for (RecipeHolder<?> holder : recipes.recipeMap().byType(RecipeType.CRAFTING)) {
            Object recipe = holder.value();
            ItemStack result;
            List<@Nullable RecipeIngredient> grid = new ArrayList<>(Collections.nCopies(9, null));
            if (recipe instanceof ShapedRecipe shaped) {
                result = shaped.assemble(emptyInput);
                List<Optional<Ingredient>> slots = shaped.getIngredients();
                int width = shaped.getWidth();
                int height = shaped.getHeight();
                for (int row = 0; row < height; row++) {
                    for (int col = 0; col < width; col++) {
                        int patternIndex = col + row * width;
                        int gridIndex = col + row * 3;
                        if (patternIndex < slots.size() && slots.get(patternIndex).isPresent()) {
                            grid.set(gridIndex, fromIngredient(slots.get(patternIndex).get()));
                        }
                    }
                }
            } else if (recipe instanceof ShapelessRecipe shapeless) {
                result = shapeless.assemble(emptyInput);
                List<Ingredient> ingredients = shapeless.placementInfo().ingredients();
                for (int i = 0; i < ingredients.size() && i < 9; i++) {
                    grid.set(i, fromIngredient(ingredients.get(i)));
                }
            } else {
                continue;
            }
            if (result.isEmpty() || result.getItem() != want) {
                continue;
            }
            out.add(new VanillaRecipeView(List.copyOf(grid), result.copy()));
            if (out.size() >= 16) {
                break;
            }
        }
        return out;
    }

    private static RecipeIngredient fromIngredient(Ingredient ingredient) {
        List<String> ids = ingredient
                .items()
                .map(holder -> BuiltInRegistries.ITEM.getKey(holder.value()))
                .filter(java.util.Objects::nonNull)
                .map(Identifier::toString)
                .toList();
        if (ids.isEmpty()) {
            return RecipeIngredient.ofVanilla("minecraft:barrier");
        }
        if (ids.size() == 1) {
            return RecipeIngredient.ofVanilla(ids.getFirst());
        }
        return RecipeIngredient.ofChoices(ids, 1);
    }
}
