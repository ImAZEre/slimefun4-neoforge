package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.multiblock.MultiblockHandler;
import io.github.imazere.slimefun.api.multiblock.MultiblockInteraction;
import io.github.imazere.slimefun.api.recipe.RecipeIngredient;
import io.github.imazere.slimefun.api.recipe.RecipeMatcher;
import io.github.imazere.slimefun.api.recipe.RecipeRegistry;
import io.github.imazere.slimefun.api.recipe.RecipeType;
import io.github.imazere.slimefun.api.recipe.SlimefunRecipe;

/**
 * Multiblock interact crafting: matches the held Slimefun stack (or a dispenser inventory offer)
 * against a recipe family and records a craft outcome on the {@link MultiblockInteraction}.
 */
public final class MultiblockCraftLogic {
    private static final SlimefunItemId SIFTED_ORE = SlimefunItemId.parse("slimefun:sifted_ore");
    private static final SlimefunItemId[] ORE_WASHER_DUSTS = {
        SlimefunItemId.parse("slimefun:iron_dust"),
        SlimefunItemId.parse("slimefun:gold_dust"),
        SlimefunItemId.parse("slimefun:copper_dust"),
        SlimefunItemId.parse("slimefun:tin_dust"),
        SlimefunItemId.parse("slimefun:zinc_dust"),
        SlimefunItemId.parse("slimefun:aluminum_dust"),
        SlimefunItemId.parse("slimefun:magnesium_dust"),
        SlimefunItemId.parse("slimefun:lead_dust"),
        SlimefunItemId.parse("slimefun:silver_dust"),
    };

    private MultiblockCraftLogic() {}

    /**
     * Finds a shapeless recipe of {@code type} that consumes the held item (count must satisfy the
     * ingredient) and produces one result stack.
     */
    public static Optional<MultiblockInteraction.CraftOutcome> craftFromHeld(
            RecipeRegistry recipes, RecipeType type, SlimefunItemId held, int heldCount) {
        Objects.requireNonNull(recipes, "recipes");
        Objects.requireNonNull(type, "type");
        if (held == null || heldCount <= 0) {
            return Optional.empty();
        }
        LogicalItemStack offered = LogicalItemStack.ofSlimefun(held, heldCount);
        Optional<SlimefunRecipe> recipe = recipes.findShapeless(type, List.of(offered));
        if (recipe.isEmpty()) {
            return Optional.empty();
        }
        int consume = recipe.get().ingredients().stream()
                .filter(i -> !i.isEmptySlot())
                .mapToInt(RecipeIngredient::count)
                .sum();
        if (consume <= 0 || consume > heldCount) {
            return Optional.empty();
        }
        return Optional.of(new MultiblockInteraction.CraftOutcome(recipe.get().result(), consume, 1));
    }

    /**
     * Matches offered stacks (e.g. full 9-slot dispenser grid) against shaped or shapeless recipes.
     */
    public static Optional<MultiblockInteraction.CraftOutcome> craftFromOffered(
            RecipeRegistry recipes, RecipeType type, List<LogicalItemStack> offered) {
        Objects.requireNonNull(recipes, "recipes");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(offered, "offered");
        if (offered.size() == 9) {
            Optional<SlimefunRecipe> crafted = recipes.findCrafting(type, offered);
            if (crafted.isPresent()) {
                return shapedOutcome(crafted.get());
            }
        }
        if (type.equals(RecipeType.ANCIENT_ALTAR)
                && offered.size() == 9
                && offered.stream().noneMatch(stack -> stack == null)) {
            Optional<SlimefunRecipe> shaped =
                    RecipeMatcher.findCrafting(recipes.recipes(), RecipeType.ANCIENT_ALTAR, offered);
            if (shaped.isPresent()) {
                return shapedOutcome(shaped.get());
            }
        }
        List<LogicalItemStack> nonEmpty = new ArrayList<>();
        for (LogicalItemStack stack : offered) {
            if (stack != null && !stack.isEmpty()) {
                nonEmpty.add(stack);
            }
        }
        if (nonEmpty.isEmpty()) {
            return Optional.empty();
        }
        Optional<SlimefunRecipe> recipe = recipes.findShapeless(type, nonEmpty);
        if (recipe.isEmpty()) {
            return Optional.empty();
        }
        List<LogicalItemStack> consumptions = new ArrayList<>();
        for (RecipeIngredient ingredient : recipe.get().ingredients()) {
            if (!ingredient.isEmptySlot()) {
                consumptions.add(ingredient.required());
            }
        }
        return Optional.of(new MultiblockInteraction.CraftOutcome(
                recipe.get().result(), 0, 1, consumptions));
    }

    private static Optional<MultiblockInteraction.CraftOutcome> shapedOutcome(SlimefunRecipe shaped) {
        List<LogicalItemStack> consumptions = new ArrayList<>();
        for (RecipeIngredient ingredient : shaped.ingredients()) {
            if (!ingredient.isEmptySlot()) {
                consumptions.add(ingredient.required());
            }
        }
        return Optional.of(new MultiblockInteraction.CraftOutcome(shaped.result(), 0, 1, consumptions));
    }

    /** Handler that crafts from the held Slimefun item into {@link MultiblockInteraction}. */
    public static MultiblockHandler handler(RecipeRegistry recipes, RecipeType type) {
        Objects.requireNonNull(recipes, "recipes");
        Objects.requireNonNull(type, "type");
        return interaction -> tryApply(recipes, type, interaction);
    }

    public static boolean tryApply(
            RecipeRegistry recipes, RecipeType type, MultiblockInteraction interaction) {
        Objects.requireNonNull(interaction, "interaction");
        if (type.id().equals("slimefun:ore_washer")) {
            Optional<MultiblockInteraction.CraftOutcome> washer = tryOreWasher(interaction);
            if (washer.isPresent()) {
                interaction.acceptCraft(washer.get());
                return true;
            }
        }
        Optional<SlimefunItemId> held = interaction.heldItemId();
        if (held.isPresent()) {
            Optional<MultiblockInteraction.CraftOutcome> outcome =
                    craftFromHeld(recipes, type, held.get(), interaction.heldCount());
            if (outcome.isPresent()) {
                interaction.acceptCraft(outcome.get());
                return true;
            }
        }
        Optional<MultiblockInteraction.CraftOutcome> fromInv =
                craftFromOffered(recipes, type, interaction.inventoryOffer());
        if (fromInv.isEmpty()) {
            return false;
        }
        interaction.acceptCraft(fromInv.get());
        return true;
    }

    private static Optional<MultiblockInteraction.CraftOutcome> tryOreWasher(
            MultiblockInteraction interaction) {
        Optional<MultiblockInteraction.CraftOutcome> fromHeld =
                consumeSiftedFromHeld(interaction);
        if (fromHeld.isPresent()) {
            return fromHeld;
        }
        return consumeSiftedFromInventory(interaction);
    }

    private static Optional<MultiblockInteraction.CraftOutcome> consumeSiftedFromHeld(
            MultiblockInteraction interaction) {
        return interaction
                .heldItemId()
                .filter(SIFTED_ORE::equals)
                .filter(id -> interaction.heldCount() >= 1)
                .map(id -> randomDustOutcome(1, List.of()));
    }

    private static Optional<MultiblockInteraction.CraftOutcome> consumeSiftedFromInventory(
            MultiblockInteraction interaction) {
        for (LogicalItemStack stack : interaction.inventoryOffer()) {
            if (stack == null
                    || stack.isEmpty()
                    || stack.slimefunId().filter(SIFTED_ORE::equals).isEmpty()) {
                continue;
            }
            if (stack.count() < 1) {
                return Optional.empty();
            }
            return Optional.of(randomDustOutcome(
                    0,
                    List.of(LogicalItemStack.ofSlimefun(SIFTED_ORE, 1))));
        }
        return Optional.empty();
    }

    private static MultiblockInteraction.CraftOutcome randomDustOutcome(
            int consumeHeld, List<LogicalItemStack> inventoryConsumptions) {
        SlimefunItemId dust = ORE_WASHER_DUSTS[ThreadLocalRandom.current().nextInt(ORE_WASHER_DUSTS.length)];
        return new MultiblockInteraction.CraftOutcome(
                dust, consumeHeld, 1, inventoryConsumptions == null ? List.of() : inventoryConsumptions);
    }
}