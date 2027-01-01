package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.inventory.MenuSlotRole;
import io.github.imazere.slimefun.api.inventory.MenuSlotSpec;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.recipe.RecipeIngredient;
import io.github.imazere.slimefun.api.recipe.RecipeRegistry;
import io.github.imazere.slimefun.api.recipe.RecipeType;
import io.github.imazere.slimefun.api.recipe.SlimefunRecipe;

/**
 * Menu-backed recipe consume / produce helpers for core machine tickers.
 */
public final class MenuProcessing {
    private MenuProcessing() {}

    public static List<LogicalItemStack> nonEmptyInputs(BlockMenu menu) {
        Objects.requireNonNull(menu, "menu");
        List<LogicalItemStack> offered = new ArrayList<>();
        for (int slot : inputSlots(menu)) {
            LogicalItemStack stack = menu.get(slot);
            if (!stack.isEmpty()) {
                offered.add(stack);
            }
        }
        return offered;
    }

    public static Optional<SlimefunRecipe> findRecipe(
            RecipeRegistry recipes, RecipeType type, BlockMenu menu) {
        Objects.requireNonNull(recipes, "recipes");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(menu, "menu");
        List<Integer> inputs = inputSlots(menu);
        if (inputs.size() >= 9) {
            List<LogicalItemStack> grid = new ArrayList<>();
            for (int i = 0; i < 9; i++) {
                grid.add(menu.get(inputs.get(i)));
            }
            Optional<SlimefunItemId> preferred = preferredOutputResult(menu);
            Optional<SlimefunRecipe> shaped = preferred
                    .flatMap(id -> recipes.findCrafting(type, grid, id))
                    .or(() -> recipes.findCrafting(type, grid));
            if (shaped.isPresent()) {
                return shaped;
            }
        }
        List<LogicalItemStack> offered = nonEmptyInputs(menu);
        if (offered.isEmpty()) {
            return Optional.empty();
        }
        return recipes.findShapeless(type, offered);
    }

    /**
     * Consumes recipe ingredients from INPUT/BOTH slots and inserts {@code amount} of the result
     * into OUTPUT/BOTH slots.
     *
     * @return {@code true} when ingredients were removed and the full result amount fitted
     */
    public static boolean consumeAndProduce(BlockMenu menu, SlimefunRecipe recipe, int amount) {
        Objects.requireNonNull(menu, "menu");
        Objects.requireNonNull(recipe, "recipe");
        if (amount <= 0) {
            return false;
        }
        if (!canFitOutput(menu, recipe.result(), amount)) {
            return false;
        }
        if (!consumeIngredients(menu, recipe.ingredients())) {
            return false;
        }
        return insertOutput(menu, LogicalItemStack.ofSlimefun(recipe.result(), amount)) == 0;
    }

    public static boolean consumeIngredients(BlockMenu menu, List<RecipeIngredient> ingredients) {
        Objects.requireNonNull(menu, "menu");
        Objects.requireNonNull(ingredients, "ingredients");
        for (RecipeIngredient ingredient : ingredients) {
            if (ingredient.isEmptySlot()) {
                continue;
            }
            if (countMatching(menu, ingredient) < ingredient.count()) {
                return false;
            }
        }
        for (RecipeIngredient ingredient : ingredients) {
            if (ingredient.isEmptySlot()) {
                continue;
            }
            int remaining = ingredient.count();
            for (int slot : inputSlots(menu)) {
                if (remaining <= 0) {
                    break;
                }
                LogicalItemStack current = menu.get(slot);
                if (!matchesIdentity(ingredient, current)) {
                    continue;
                }
                int take = Math.min(remaining, current.count());
                int left = current.count() - take;
                menu.set(slot, left == 0 ? LogicalItemStack.EMPTY : current.withCount(left));
                remaining -= take;
            }
            if (remaining > 0) {
                return false;
            }
        }
        return true;
    }

    public static int insertOutput(BlockMenu menu, LogicalItemStack stack) {
        Objects.requireNonNull(menu, "menu");
        Objects.requireNonNull(stack, "stack");
        if (stack.isEmpty()) {
            return 0;
        }
        return insertInto(menu, stack, outputSlots(menu));
    }

    /**
     * Inserts into cargo destination INPUT slots (skips the reserved filter INPUT). Returns leftover
     * count that did not fit.
     */
    public static int insertCargo(BlockMenu menu, LogicalItemStack stack) {
        Objects.requireNonNull(menu, "menu");
        Objects.requireNonNull(stack, "stack");
        if (stack.isEmpty()) {
            return 0;
        }
        return insertInto(menu, stack, cargoInsertSlots(menu));
    }

    public static boolean canFitOutput(BlockMenu menu, SlimefunItemId resultId, int amount) {
        LogicalItemStack probe = LogicalItemStack.ofSlimefun(resultId, amount);
        int remaining = amount;
        for (int slot : outputSlots(menu)) {
            if (remaining <= 0) {
                break;
            }
            LogicalItemStack current = menu.get(slot);
            if (current.isEmpty()) {
                remaining = 0;
                break;
            }
            if (!current.sameItem(probe)) {
                continue;
            }
            remaining -= Math.min(remaining, 64 - current.count());
        }
        return remaining <= 0;
    }

    /**
     * Cargo whitelist templates: the last INPUT slot (slot 12 on the standard 3-row I/O preset).
     * Empty = allow all identities. Reserved so filter stacks do not compete with cargo inserts.
     */
    public static List<LogicalItemStack> filterTemplates(BlockMenu menu) {
        Objects.requireNonNull(menu, "menu");
        OptionalInt filterSlot = filterSlot(menu);
        if (filterSlot.isEmpty()) {
            return List.of();
        }
        LogicalItemStack stack = menu.get(filterSlot.getAsInt());
        return stack.isEmpty() ? List.of() : List.of(stack);
    }

    /** {@code true} when {@code templates} is empty or {@code stack} matches any template. */
    public static boolean matchesAnyTemplate(LogicalItemStack stack, List<LogicalItemStack> templates) {
        Objects.requireNonNull(stack, "stack");
        Objects.requireNonNull(templates, "templates");
        if (stack.isEmpty()) {
            return false;
        }
        if (templates.isEmpty()) {
            return true;
        }
        for (LogicalItemStack template : templates) {
            if (!template.isEmpty() && stack.sameItem(template)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Moves up to {@code maxAmount} items from the first extractable stack in {@code from} into
     * {@code to}'s insertable slots (or voids when {@code to} is null).
     *
     * @return amount moved
     */
    public static int transferStacks(BlockMenu from, BlockMenu to, int maxAmount) {
        return transferStacksMatching(from, to, maxAmount, List.of());
    }

    /**
     * Like {@link #transferStacks} but skips extractable stacks that do not match any entry in
     * {@code allowedTemplates}. An empty template list allows all identities. Destination inserts
     * skip the reserved filter INPUT slot.
     *
     * @return amount moved
     */
    public static int transferStacksMatching(
            BlockMenu from, BlockMenu to, int maxAmount, List<LogicalItemStack> allowedTemplates) {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(allowedTemplates, "allowedTemplates");
        if (maxAmount <= 0) {
            return 0;
        }
        for (int slot : extractSlots(from)) {
            LogicalItemStack current = from.get(slot);
            if (current.isEmpty() || !matchesAnyTemplate(current, allowedTemplates)) {
                continue;
            }
            int take = Math.min(maxAmount, current.count());
            LogicalItemStack moving = current.withCount(take);
            if (to == null) {
                int left = current.count() - take;
                from.set(slot, left == 0 ? LogicalItemStack.EMPTY : current.withCount(left));
                return take;
            }
            int leftover = insertInto(to, moving, cargoInsertSlots(to));
            int moved = take - leftover;
            if (moved <= 0) {
                continue;
            }
            int left = current.count() - moved;
            from.set(slot, left == 0 ? LogicalItemStack.EMPTY : current.withCount(left));
            return moved;
        }
        return 0;
    }

    /** INPUT slots excluding the reserved filter slot (last INPUT). */
    private static List<Integer> cargoInsertSlots(BlockMenu menu) {
        List<Integer> inputs = inputSlots(menu);
        if (inputs.size() <= 1) {
            return inputs;
        }
        return inputs.subList(0, inputs.size() - 1);
    }

    private static OptionalInt filterSlot(BlockMenu menu) {
        List<Integer> inputs = inputSlots(menu);
        if (inputs.isEmpty()) {
            return OptionalInt.empty();
        }
        return OptionalInt.of(inputs.get(inputs.size() - 1));
    }

    private static int insertInto(BlockMenu menu, LogicalItemStack stack, List<Integer> slots) {
        int remaining = stack.count();
        for (int slot : slots) {
            if (remaining <= 0) {
                break;
            }
            LogicalItemStack current = menu.get(slot);
            if (current.isEmpty()) {
                menu.set(slot, stack.withCount(remaining));
                remaining = 0;
                break;
            }
            if (!current.sameItem(stack)) {
                continue;
            }
            int space = 64 - current.count();
            if (space <= 0) {
                continue;
            }
            int moved = Math.min(space, remaining);
            menu.set(slot, current.withCount(current.count() + moved));
            remaining -= moved;
        }
        return remaining;
    }

    private static List<Integer> extractSlots(BlockMenu menu) {
        List<Integer> preferred = new ArrayList<>();
        List<Integer> fallback = new ArrayList<>();
        for (int i = 0; i < menu.size(); i++) {
            MenuSlotRole role = menu.preset().slot(i).orElseThrow().role();
            if (role == MenuSlotRole.OUTPUT) {
                preferred.add(i);
            } else if (role == MenuSlotRole.BOTH) {
                fallback.add(i);
            }
        }
        return preferred.isEmpty() ? fallback : preferred;
    }

    private static int countMatching(BlockMenu menu, RecipeIngredient ingredient) {
        int total = 0;
        for (int slot : inputSlots(menu)) {
            LogicalItemStack current = menu.get(slot);
            if (matchesIdentity(ingredient, current)) {
                total += current.count();
            }
        }
        return total;
    }

    private static boolean matchesIdentity(RecipeIngredient ingredient, LogicalItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        return ingredient.matches(stack.withCount(Math.max(stack.count(), ingredient.count())));
    }

    public static List<Integer> inputSlotIndices(BlockMenu menu) {
        return inputSlots(menu);
    }

    /** Output-slot slimefun item used to disambiguate colliding shaped crafts (auto crafters). */
    public static Optional<SlimefunItemId> preferredOutputResult(BlockMenu menu) {
        Objects.requireNonNull(menu, "menu");
        for (int slot : extractSlots(menu)) {
            LogicalItemStack stack = menu.get(slot);
            Optional<SlimefunItemId> id = stack.slimefunId();
            if (id.isPresent() && !stack.isEmpty()) {
                return id;
            }
        }
        return Optional.empty();
    }

    private static List<Integer> inputSlots(BlockMenu menu) {
        List<Integer> preferred = new ArrayList<>();
        List<Integer> fallback = new ArrayList<>();
        for (int i = 0; i < menu.size(); i++) {
            MenuSlotRole role = menu.preset().slot(i).orElseThrow().role();
            if (role == MenuSlotRole.INPUT) {
                preferred.add(i);
            } else if (role == MenuSlotRole.BOTH) {
                fallback.add(i);
            }
        }
        return preferred.isEmpty() ? fallback : preferred;
    }

    private static List<Integer> outputSlots(BlockMenu menu) {
        List<Integer> preferred = new ArrayList<>();
        List<Integer> fallback = new ArrayList<>();
        for (int i = 0; i < menu.size(); i++) {
            MenuSlotRole role = menu.preset().slot(i).orElseThrow().role();
            if (role == MenuSlotRole.OUTPUT) {
                preferred.add(i);
            } else if (role == MenuSlotRole.BOTH) {
                fallback.add(i);
            }
        }
        return preferred.isEmpty() ? fallback : preferred;
    }
}
