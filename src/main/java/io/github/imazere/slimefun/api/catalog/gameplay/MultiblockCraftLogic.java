package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;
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
 * Multiblock interact crafting: matches the held stack (or a dispenser inventory offer) against a
 * recipe family and records a craft outcome on the {@link MultiblockInteraction}.
 */
public final class MultiblockCraftLogic {
    private static final SlimefunItemId SIFTED_ORE = SlimefunItemId.parse("slimefun:sifted_ore");
    private static final SlimefunItemId STONE_CHUNK = SlimefunItemId.parse("slimefun:stone_chunk");
    private static final SlimefunItemId TABLE_SAW = SlimefunItemId.parse("slimefun:table_saw");
    private static final Map<String, String> LOG_TO_PLANKS = Map.ofEntries(
            Map.entry("minecraft:oak_log", "minecraft:oak_planks"),
            Map.entry("minecraft:spruce_log", "minecraft:spruce_planks"),
            Map.entry("minecraft:birch_log", "minecraft:birch_planks"),
            Map.entry("minecraft:jungle_log", "minecraft:jungle_planks"),
            Map.entry("minecraft:acacia_log", "minecraft:acacia_planks"),
            Map.entry("minecraft:dark_oak_log", "minecraft:dark_oak_planks"),
            Map.entry("minecraft:mangrove_log", "minecraft:mangrove_planks"),
            Map.entry("minecraft:cherry_log", "minecraft:cherry_planks"),
            Map.entry("minecraft:crimson_stem", "minecraft:crimson_planks"),
            Map.entry("minecraft:warped_stem", "minecraft:warped_planks"),
            Map.entry("minecraft:stripped_oak_log", "minecraft:oak_planks"),
            Map.entry("minecraft:stripped_spruce_log", "minecraft:spruce_planks"),
            Map.entry("minecraft:stripped_birch_log", "minecraft:birch_planks"),
            Map.entry("minecraft:stripped_jungle_log", "minecraft:jungle_planks"),
            Map.entry("minecraft:stripped_acacia_log", "minecraft:acacia_planks"),
            Map.entry("minecraft:stripped_dark_oak_log", "minecraft:dark_oak_planks"),
            Map.entry("minecraft:stripped_mangrove_log", "minecraft:mangrove_planks"),
            Map.entry("minecraft:stripped_cherry_log", "minecraft:cherry_planks"),
            Map.entry("minecraft:stripped_crimson_stem", "minecraft:crimson_planks"),
            Map.entry("minecraft:stripped_warped_stem", "minecraft:warped_planks"),
            Map.entry("minecraft:oak_wood", "minecraft:oak_planks"),
            Map.entry("minecraft:spruce_wood", "minecraft:spruce_planks"),
            Map.entry("minecraft:birch_wood", "minecraft:birch_planks"),
            Map.entry("minecraft:jungle_wood", "minecraft:jungle_planks"),
            Map.entry("minecraft:acacia_wood", "minecraft:acacia_planks"),
            Map.entry("minecraft:dark_oak_wood", "minecraft:dark_oak_planks"),
            Map.entry("minecraft:mangrove_wood", "minecraft:mangrove_planks"),
            Map.entry("minecraft:cherry_wood", "minecraft:cherry_planks"),
            Map.entry("minecraft:crimson_hyphae", "minecraft:crimson_planks"),
            Map.entry("minecraft:warped_hyphae", "minecraft:warped_planks"));

    private MultiblockCraftLogic() {}

    public static Optional<MultiblockInteraction.CraftOutcome> craftFromHeld(
            RecipeRegistry recipes, RecipeType type, SlimefunItemId held, int heldCount) {
        if (held == null || heldCount <= 0) {
            return Optional.empty();
        }
        return craftFromHeld(recipes, type, recipe -> true, LogicalItemStack.ofSlimefun(held, heldCount));
    }

    public static Optional<MultiblockInteraction.CraftOutcome> craftFromHeld(
            RecipeRegistry recipes,
            RecipeType type,
            Predicate<SlimefunRecipe> recipeFilter,
            LogicalItemStack held) {
        Objects.requireNonNull(recipes, "recipes");
        Objects.requireNonNull(type, "type");
        if (held == null || held.isEmpty()) {
            return Optional.empty();
        }
        Optional<SlimefunRecipe> recipe = recipes.findShapeless(type, List.of(held)).filter(recipeFilter);
        if (recipe.isEmpty()) {
            return Optional.empty();
        }
        int consume = recipe.get().ingredients().stream()
                .filter(i -> !i.isEmptySlot())
                .mapToInt(RecipeIngredient::count)
                .sum();
        if (consume <= 0 || consume > held.count()) {
            return Optional.empty();
        }
        return Optional.of(new MultiblockInteraction.CraftOutcome(
                recipe.get().result(), consume, recipe.get().resultCount()));
    }

    public static Optional<MultiblockInteraction.CraftOutcome> craftFromOffered(
            RecipeRegistry recipes, RecipeType type, List<LogicalItemStack> offered) {
        return craftFromOffered(recipes, type, recipe -> true, offered, Optional.empty());
    }

    public static Optional<MultiblockInteraction.CraftOutcome> craftFromOffered(
            RecipeRegistry recipes,
            RecipeType type,
            Predicate<SlimefunRecipe> recipeFilter,
            List<LogicalItemStack> offered) {
        return craftFromOffered(recipes, type, recipeFilter, offered, Optional.empty());
    }

    public static Optional<MultiblockInteraction.CraftOutcome> craftFromOffered(
            RecipeRegistry recipes,
            RecipeType type,
            Predicate<SlimefunRecipe> recipeFilter,
            List<LogicalItemStack> offered,
            Optional<SlimefunItemId> preferredResult) {
        return craftFromOffered(recipes, type, recipeFilter, offered, 0L);
    }

    public static Optional<MultiblockInteraction.CraftOutcome> craftFromOffered(
            RecipeRegistry recipes,
            RecipeType type,
            Predicate<SlimefunRecipe> recipeFilter,
            List<LogicalItemStack> offered,
            long stationKey) {
        Objects.requireNonNull(recipes, "recipes");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(offered, "offered");
        if (offered.size() == 9) {
            Optional<SlimefunRecipe> crafted = recipes.findCraftingAtStation(type, offered, stationKey)
                    .filter(recipeFilter);
            if (crafted.isPresent()) {
                return shapedOutcome(crafted.get());
            }
        }
        if (type.equals(RecipeType.ANCIENT_ALTAR)
                && offered.size() == 9
                && offered.stream().noneMatch(stack -> stack == null)) {
            Optional<SlimefunRecipe> shaped = RecipeMatcher.findCrafting(
                            recipes.recipes(), RecipeType.ANCIENT_ALTAR, offered)
                    .filter(recipeFilter);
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
        if (isOreWasherType(type) && isOnlySiftedOffer(nonEmpty)) {
            return Optional.of(randomDustOutcome(0, List.of(LogicalItemStack.ofSlimefun(SIFTED_ORE, 1))));
        }
        Optional<SlimefunRecipe> recipe = recipes.findShapeless(type, nonEmpty).filter(recipeFilter);
        if (recipe.isEmpty()) {
            return Optional.empty();
        }
        if (OreWasherProcessing.isSiftedOnlyWash(recipe.get())) {
            return Optional.of(randomDustOutcome(0, List.of(LogicalItemStack.ofSlimefun(SIFTED_ORE, 1))));
        }
        List<LogicalItemStack> consumptions = new ArrayList<>();
        for (RecipeIngredient ingredient : recipe.get().ingredients()) {
            if (!ingredient.isEmptySlot()) {
                consumptions.add(ingredient.required());
            }
        }
        return Optional.of(new MultiblockInteraction.CraftOutcome(
                recipe.get().result(), 0, recipe.get().resultCount(), consumptions));
    }

    private static boolean isOreWasherType(RecipeType type) {
        return type.id().equals("slimefun:ore_washer");
    }

    private static boolean isOnlySiftedOffer(List<LogicalItemStack> nonEmpty) {
        for (LogicalItemStack stack : nonEmpty) {
            if (stack.slimefunId().filter(SIFTED_ORE::equals).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private static Optional<MultiblockInteraction.CraftOutcome> shapedOutcome(SlimefunRecipe shaped) {
        List<LogicalItemStack> consumptions = new ArrayList<>();
        for (RecipeIngredient ingredient : shaped.ingredients()) {
            if (!ingredient.isEmptySlot()) {
                consumptions.add(ingredient.required());
            }
        }
        return Optional.of(new MultiblockInteraction.CraftOutcome(
                shaped.result(), 0, shaped.resultCount(), consumptions));
    }

    public static MultiblockHandler handler(RecipeRegistry recipes, RecipeType type) {
        return handler(recipes, type, recipe -> true);
    }

    public static MultiblockHandler makeshiftSmelteryHandler(RecipeRegistry recipes) {
        return handler(recipes, RecipeType.SMELTERY, MultiblockCraftLogic::isSimpleSmelteryRecipe);
    }

    public static MultiblockHandler tableSawHandler() {
        return interaction -> {
            if (!"table_saw".equals(interaction.definition().id().path())) {
                return false;
            }
            LogicalItemStack held = interaction.heldStack();
            if (held.isEmpty() || held.count() < 1) {
                return false;
            }
            Optional<String> itemId = held.vanillaItemId();
            if (itemId.isEmpty()) {
                return false;
            }
            String id = itemId.get();
            String planks = LOG_TO_PLANKS.get(id);
            if (planks != null) {
                interaction.acceptCraft(new MultiblockInteraction.CraftOutcome(
                        TABLE_SAW,
                        1,
                        8,
                        List.of(),
                        Optional.of(LogicalItemStack.ofVanilla(planks, 8))));
                return true;
            }
            if (id.endsWith("_planks")) {
                interaction.acceptCraft(new MultiblockInteraction.CraftOutcome(
                        TABLE_SAW,
                        1,
                        4,
                        List.of(),
                        Optional.of(LogicalItemStack.ofVanilla("minecraft:stick", 4))));
                return true;
            }
            return false;
        };
    }

    private static boolean isSimpleSmelteryRecipe(SlimefunRecipe recipe) {
        long nonEmpty = recipe.ingredients().stream().filter(i -> !i.isEmptySlot()).count();
        return nonEmpty <= 1;
    }

    public static MultiblockHandler handler(
            RecipeRegistry recipes, RecipeType type, Predicate<SlimefunRecipe> recipeFilter) {
        Objects.requireNonNull(recipes, "recipes");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(recipeFilter, "recipeFilter");
        return interaction -> tryApply(recipes, type, recipeFilter, interaction);
    }

    public static boolean tryApply(
            RecipeRegistry recipes,
            RecipeType type,
            Predicate<SlimefunRecipe> recipeFilter,
            MultiblockInteraction interaction) {
        Objects.requireNonNull(interaction, "interaction");
        long stationKey = interaction.matched().containerBlockPos()
                .map(pos -> io.github.imazere.slimefun.api.recipe.CollidingShapedCraftPicker.keyFrom(pos))
                .orElseGet(() -> io.github.imazere.slimefun.api.recipe.CollidingShapedCraftPicker.keyFrom(
                        new io.github.imazere.slimefun.api.recipe.CollidingShapedCraftPicker.MatchedMultiblockOrigin(
                                interaction.matched().originX(),
                                interaction.matched().originY(),
                                interaction.matched().originZ())));
        Optional<MultiblockInteraction.CraftOutcome> fromInv = craftFromOffered(
                recipes, type, recipeFilter, interaction.inventoryOffer(), stationKey);
        if (fromInv.isPresent()) {
            interaction.acceptCraft(fromInv.get());
            return true;
        }
        LogicalItemStack held = interaction.heldStack();
        if (!held.isEmpty()) {
            Optional<MultiblockInteraction.CraftOutcome> outcome = craftFromHeld(recipes, type, recipeFilter, held);
            if (outcome.isPresent()) {
                interaction.acceptCraft(outcome.get());
                return true;
            }
            if (isOreWasherType(type)) {
                Optional<MultiblockInteraction.CraftOutcome> sifted = consumeSiftedFromHeld(interaction);
                if (sifted.isPresent()) {
                    interaction.acceptCraft(sifted.get());
                    return true;
                }
            }
        }
        return false;
    }

    private static Optional<MultiblockInteraction.CraftOutcome> consumeSiftedFromHeld(
            MultiblockInteraction interaction) {
        LogicalItemStack held = interaction.heldStack();
        if (held.isEmpty() || held.slimefunId().filter(SIFTED_ORE::equals).isEmpty()) {
            return Optional.empty();
        }
        if (held.count() < 1) {
            return Optional.empty();
        }
        return Optional.of(randomDustOutcome(1, List.of()));
    }

    private static MultiblockInteraction.CraftOutcome randomDustOutcome(
            int consumeHeld, List<LogicalItemStack> inventoryConsumptions) {
        SlimefunItemId dust = OreWasherProcessing.randomDustId();
        return new MultiblockInteraction.CraftOutcome(
                dust, consumeHeld, 1, inventoryConsumptions == null ? List.of() : inventoryConsumptions);
    }

    public static Optional<ItemStackBonus> oreWasherBonus(MultiblockInteraction.CraftOutcome outcome) {
        if (!outcome.result().path().endsWith("_dust")) {
            return Optional.empty();
        }
        return Optional.of(new ItemStackBonus(STONE_CHUNK, 1));
    }

    public record ItemStackBonus(SlimefunItemId item, int count) {}
}