package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.recipe.RecipeRegistry;
import io.github.imazere.slimefun.api.recipe.RecipeType;
import io.github.imazere.slimefun.api.recipe.SlimefunRecipe;

/** Resolves ambiguous food-fabricator / food-composter matches using crop ingredient identity. */
public final class OrganicFoodRecipeLogic {
  private static final SlimefunItemId CAN = SlimefunItemId.parse("slimefun:can");

  private static final Map<String, String> CROP_TO_ORGANIC = Map.ofEntries(
      Map.entry("minecraft:wheat", "organic_food_wheat"),
      Map.entry("minecraft:apple", "organic_food_apple"),
      Map.entry("minecraft:beetroot", "organic_food_beetroot"),
      Map.entry("minecraft:carrot", "organic_food_carrot"),
      Map.entry("minecraft:cocoa_beans", "organic_food_cocoa"),
      Map.entry("minecraft:dried_kelp", "organic_food_kelp"),
      Map.entry("minecraft:melon_slice", "organic_food_melon"),
      Map.entry("minecraft:potato", "organic_food_potato"),
      Map.entry("minecraft:seagrass", "organic_food_seagrass"),
      Map.entry("minecraft:wheat_seeds", "organic_food_seeds"),
      Map.entry("minecraft:sweet_berries", "organic_food_sweet_berries"));

  private OrganicFoodRecipeLogic() {}

  public static Optional<SlimefunRecipe> findMachineRecipe(
      RecipeRegistry recipes, RecipeType type, BlockMenu menu) {
    Objects.requireNonNull(recipes, "recipes");
    Objects.requireNonNull(type, "type");
    Objects.requireNonNull(menu, "menu");
     String typeId = type.id();
    if ("slimefun:food_fabricator".equals(typeId)) {
      return resolveFabricator(recipes, type, menu).or(() -> MenuProcessing.findRecipe(recipes, type, menu));
    }
    if ("slimefun:food_composter".equals(typeId)) {
      return resolveComposter(recipes, type, menu).or(() -> MenuProcessing.findRecipe(recipes, type, menu));
    }
    return MenuProcessing.findRecipe(recipes, type, menu);
  }

  private static Optional<SlimefunRecipe> resolveFabricator(
      RecipeRegistry recipes, RecipeType type, BlockMenu menu) {
    List<Integer> inputs = MenuProcessing.inputSlotIndices(menu);
    if (inputs.size() >= 9) {
      LogicalItemStack can = menu.get(inputs.get(0));
      LogicalItemStack crop = menu.get(inputs.get(1));
      if (can.slimefunId().filter(CAN::equals).isPresent()) {
        Optional<String> cropId = crop.vanillaItemId();
        if (cropId.isPresent()) {
          String organicPath = CROP_TO_ORGANIC.get(cropId.get());
          if (organicPath != null) {
            SlimefunItemId result = SlimefunItemId.parse("slimefun:" + organicPath);
            List<LogicalItemStack> grid = new java.util.ArrayList<>();
            for (int i = 0; i < 9; i++) {
              grid.add(menu.get(inputs.get(i)));
            }
            Optional<SlimefunRecipe> shaped = recipes.findCrafting(type, grid, result);
            if (shaped.isPresent()) {
              return shaped;
            }
          }
        }
      }
    }
    List<LogicalItemStack> offered = MenuProcessing.nonEmptyInputs(menu);
    if (offered.size() != 2) {
      return Optional.empty();
    }
    boolean hasCan =
        offered.stream().anyMatch(s -> s.slimefunId().filter(CAN::equals).isPresent());
    if (!hasCan) {
      return Optional.empty();
    }
  Optional<LogicalItemStack> cropStack = offered.stream()
        .filter(s -> s.vanillaItemId().isPresent())
        .findFirst();
    if (cropStack.isEmpty()) {
      return Optional.empty();
    }
    String organicPath = CROP_TO_ORGANIC.get(cropStack.get().vanillaItemId().get());
    if (organicPath == null) {
      return Optional.empty();
    }
    SlimefunItemId result = SlimefunItemId.parse("slimefun:" + organicPath);
    return recipes.findShapeless(type, offered).stream()
        .filter(r -> r.result().equals(result))
        .findFirst();
  }

  private static Optional<SlimefunRecipe> resolveComposter(
      RecipeRegistry recipes, RecipeType type, BlockMenu menu) {
    List<LogicalItemStack> offered = MenuProcessing.nonEmptyInputs(menu);
    if (offered.size() == 2
        && offered.stream()
                .allMatch(s -> s.slimefunId()
                        .map(id -> "organic_food_wheat".equals(id.path()))
                        .orElse(false))) {
      return recipes.findShapeless(type, offered).stream()
          .filter(r -> "organic_food".equals(r.result().path()))
          .findFirst();
    }
    if (offered.size() != 1) {
      return Optional.empty();
    }
    Optional<SlimefunItemId> organic = offered.get(0).slimefunId();
    if (organic.isEmpty()) {
      return Optional.empty();
    }
    String path = organic.get().path();
    if (!path.startsWith("organic_food")) {
      return Optional.empty();
    }
    String fertilizerPath = path.replace("organic_food", "fertilizer");
    SlimefunItemId fertResult = SlimefunItemId.parse("slimefun:" + fertilizerPath);
    return recipes.byType(type).stream()
        .filter(r -> r.result().equals(fertResult) && matchesSingleInput(r, offered.get(0)))
        .findFirst();
  }

  private static boolean matchesSingleInput(SlimefunRecipe recipe, LogicalItemStack stack) {
    if (recipe.ingredients().size() == 9) {
      if (stack.isEmpty() || !recipe.ingredients().get(0).matches(stack)) {
        return false;
      }
      for (int i = 1; i < 9; i++) {
        if (!recipe.ingredients().get(i).isEmptySlot()) {
          return false;
        }
      }
      return true;
    }
    return recipe.ingredients().size() == 1 && recipe.ingredients().get(0).matches(stack);
  }
}