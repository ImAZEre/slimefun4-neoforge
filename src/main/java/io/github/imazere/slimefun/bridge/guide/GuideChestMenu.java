package io.github.imazere.slimefun.bridge.guide;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiPredicate;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.util.Prediction;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import org.jspecify.annotations.Nullable;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.guide.GuideBookSession;
import io.github.imazere.slimefun.api.guide.GuideMode;
import io.github.imazere.slimefun.api.guide.GuideWorldSettings;
import io.github.imazere.slimefun.api.guide.ItemGroup;
import io.github.imazere.slimefun.api.guide.Research;
import io.github.imazere.slimefun.api.i18n.GuideKeys;
import io.github.imazere.slimefun.api.i18n.LanguagePack;
import io.github.imazere.slimefun.api.i18n.LanguagePackRegistry;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.item.SlimefunItem;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.recipe.RecipeIngredient;
import io.github.imazere.slimefun.api.recipe.SlimefunRecipe;
import io.github.imazere.slimefun.bridge.inventory.LogicalItemStackBridge;

/**
 * Opens the Slimefun guide using {@link GuideBookMenu} — ChestMenu-parity layout vs upstream.
 */
public final class GuideChestMenu {
    private static final int SIZE = GuideBookMenu.SIZE;
    private static final int[] RECIPE_SLOTS = {3, 4, 5, 12, 13, 14, 21, 22, 23};
    private static final int CONTENT_START = 9;
    private static final int CONTENT_END = 45; // exclusive
    private static final int PREV_SLOT = 46;
    private static final int NEXT_SLOT = 52;

    private GuideChestMenu() {}

    public static GuideBookSession openSession(ServerPlayer player) {
        return openSession(player, GuideMode.SURVIVAL);
    }

    public static GuideBookSession openSession(ServerPlayer player, GuideMode mode) {
        Objects.requireNonNull(player, "player");
        GuideBookSession session = GuideSessionTracker.getOrCreate(player);
        session.setMode(Objects.requireNonNull(mode, "mode"));
        session.openHome();
        return session;
    }

    public static void open(ServerPlayer player) {
        open(player, openSession(player));
    }

    public static void open(ServerPlayer player, GuideMode mode) {
        open(player, openSession(player, mode));
    }

    public static void open(ServerPlayer player, GuideBookSession session) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(session, "session");
        if (!isGuideAllowedInWorld(player)) {
            player.sendSystemMessage(Component.literal(tr(session, GuideKeys.WORLD_DISABLED)));
            return;
        }
        GuideSessionTracker.put(player, session);
        player.openMenu(new Provider(session));
    }

    public static boolean isGuideAllowedInWorld(ServerPlayer player) {
        var id = player.level().dimension().identifier();
        GuideWorldSettings worlds = Slimefun.api().guide().worlds();
        return worlds.isWorldEnabled(id.getPath()) || worlds.isWorldEnabled(id.toString());
    }

    /** Re-opens after a navigation action (used by {@link GuideBookMenu}). */
    public static void reopen(ServerPlayer player, GuideBookSession session) {
        open(player, session);
    }

    private static final class Provider implements MenuProvider {
        private final GuideBookSession session;

        private Provider(GuideBookSession session) {
            this.session = session;
        }

        @Override
        public Component getDisplayName() {
            return Component.literal(titleFor(session));
        }

        @Override
        public @Nullable AbstractContainerMenu createMenu(
                int containerId, Inventory playerInventory, Player player) {
            SimpleContainer container = new SimpleContainer(SIZE);
            List<BiPredicate<GuideBookSession, ServerPlayer>> actions = new ArrayList<>(SIZE);
            for (int i = 0; i < SIZE; i++) {
                actions.add((s, p) -> false);
            }
            populate(session, container, actions);
            if (session.pageType() == io.github.imazere.slimefun.api.guide.GuidePageType.ITEM
                    && player instanceof ServerPlayer serverPlayer) {
                session.focusId().ifPresent(itemId -> {
                    if (Slimefun.api().recipes().byResult(itemId).isEmpty()) {
                        fillVanillaFromPlayer(session, container, actions, itemId, serverPlayer);
                    }
                });
            }
            return new GuideBookMenu(containerId, playerInventory, container, session, actions);
        }
    }

    private static String titleFor(GuideBookSession session) {
        String modeTag = session.mode().isCheat() ? " (Cheat)" : "";
        return switch (session.pageType()) {
            case HOME -> "Slimefun Guide" + modeTag;
            case GROUP -> "Group: " + session.focusId().map(Object::toString).orElse("?");
            case RESEARCH_LIST -> "Researches";
            case RESEARCH -> "Research: " + session.focusId().map(Object::toString).orElse("?");
            case ITEM -> "Recipe: " + session.focusId().map(Object::toString).orElse("?");
            case SEARCH -> "Search: " + session.searchTerm().orElse("?");
            case SETTINGS -> "Guide Settings";
            case CONTRIBUTORS -> "Contributors";
            case LANGUAGES -> "Languages";
        };
    }

    private static void populate(
            GuideBookSession session,
            SimpleContainer container,
            List<BiPredicate<GuideBookSession, ServerPlayer>> actions) {
        container.clearContent();
        for (int i = 0; i < actions.size(); i++) {
            actions.set(i, (s, p) -> false);
        }

        switch (session.pageType()) {
            case HOME -> populateHome(session, container, actions);
            case GROUP -> populateGroup(session, container, actions);
            case RESEARCH_LIST -> populateResearchList(session, container, actions);
            case RESEARCH -> populateResearch(session, container, actions);
            case ITEM -> populateItem(session, container, actions);
            case SEARCH -> populateSearch(session, container, actions);
            case SETTINGS -> populateSettings(session, container, actions);
            case CONTRIBUTORS -> populateContributors(session, container, actions);
            case LANGUAGES -> populateLanguages(session, container, actions);
        }
    }

    private static void populateHome(
            GuideBookSession session,
            SimpleContainer container,
            List<BiPredicate<GuideBookSession, ServerPlayer>> actions) {
        createHeader(session, container, actions, false);
        List<ItemGroup> groups = session.visibleGroups();
        List<ItemGroup> slice = session.pageSlice(groups);
        int slot = CONTENT_START;
        for (ItemGroup group : slice) {
            if (slot >= CONTENT_END) {
                break;
            }
            placeGroupTile(session, container, actions, slot, group);
            slot++;
        }
        addPagination(session, container, actions, groups.size());
    }

    private static void placeGroupTile(
            GuideBookSession session,
            SimpleContainer container,
            List<BiPredicate<GuideBookSession, ServerPlayer>> actions,
            int slot,
            ItemGroup group) {
        if (session.mode().isSurvival() && !session.canOpenGroup(group)) {
            String parents = group.lockedParents().stream()
                    .map(Object::toString)
                    .reduce((a, b) -> a + ", " + b)
                    .orElse("?");
            setSlot(
                    container,
                    actions,
                    slot,
                    named(Items.BARRIER, "§cLocked — " + group.displayName() + " §7(needs " + parents + ")"),
                    none());
            return;
        }
        boolean flex = Slimefun.api().guide().flexGroups().isFlex(group.id());
        setSlot(
                container,
                actions,
                slot,
                named(flex ? Items.ENDER_CHEST : Items.CHEST, group.displayName()),
                openGroup(group.id()));
    }

    private static void populateGroup(
            GuideBookSession session,
            SimpleContainer container,
            List<BiPredicate<GuideBookSession, ServerPlayer>> actions) {
        createHeader(session, container, actions, true);
        session.focusId().ifPresent(groupId -> Slimefun.api()
                .guide()
                .itemGroups()
                .get(groupId)
                .ifPresent(group -> {
                    List<Object> entries = new ArrayList<>();
                    entries.addAll(session.childGroups(groupId));
                    entries.addAll(group.items());
                    List<Object> slice = session.pageSlice(entries);
                    int slot = CONTENT_START;
                    for (Object entry : slice) {
                        if (slot >= CONTENT_END) {
                            break;
                        }
                        if (entry instanceof ItemGroup child) {
                            placeGroupTile(session, container, actions, slot, child);
                        } else if (entry instanceof SlimefunItemId itemId) {
                            placeItemTile(session, container, actions, slot, itemId);
                        }
                        slot++;
                    }
                    addPagination(session, container, actions, entries.size());
                }));
    }

    private static void placeItemTile(
            GuideBookSession session,
            SimpleContainer container,
            List<BiPredicate<GuideBookSession, ServerPlayer>> actions,
            int slot,
            SlimefunItemId itemId) {
        boolean locked = session.mode().isSurvival() && !session.canAccessItem(itemId);
        if (locked) {
            Optional<Research> research = session.researchForItem(itemId);
            String cost = research.map(r -> "cost " + r.cost() + " lv").orElse("locked");
            ItemStack stack =
                    named(Items.BARRIER, "§cLocked — " + itemId.path() + " §7(" + cost + ", click unlock)");
            setSlot(container, actions, slot, stack, unlockItem(itemId));
            return;
        }
        ItemStack stack = iconFor(itemId, false);
        if (session.mode().isCheat()) {
            setSlot(container, actions, slot, stack, cheatGive(itemId));
        } else {
            setSlot(container, actions, slot, stack, openItem(itemId));
        }
    }

    private static void populateResearchList(
            GuideBookSession session,
            SimpleContainer container,
            List<BiPredicate<GuideBookSession, ServerPlayer>> actions) {
        createHeader(session, container, actions, true);
        List<Research> researches = session.visibleResearches();
        List<Research> slice = session.pageSlice(researches);
        int slot = CONTENT_START;
        for (Research research : slice) {
            if (slot >= CONTENT_END) {
                break;
            }
            boolean unlocked = session.isResearchUnlocked(research.id());
            ItemStack stack = named(
                    unlocked ? Items.DYE.lime() : Items.DYE.gray(),
                    research.displayName() + " (cost " + research.cost() + ")");
            setSlot(container, actions, slot, stack, openResearch(research.id()));
            slot++;
        }
        addPagination(session, container, actions, researches.size());
    }

    private static void populateResearch(
            GuideBookSession session,
            SimpleContainer container,
            List<BiPredicate<GuideBookSession, ServerPlayer>> actions) {
        createHeader(session, container, actions, true);
        session.focusId().ifPresent(researchId -> Slimefun.api()
                .guide()
                .researches()
                .get(researchId)
                .ifPresent(research -> {
                    boolean unlocked = session.isResearchUnlocked(research.id());
                    setSlot(
                            container,
                            actions,
                            22,
                            named(
                                    unlocked ? Items.DYE.lime() : Items.EXPERIENCE_BOTTLE,
                                    unlocked
                                            ? "Unlocked"
                                            : "Unlock (−" + research.cost() + " levels)"),
                            unlocked ? none() : unlockFocused());
                    int slot = 28;
                    for (SlimefunItemId itemId : research.unlockedItems()) {
                        if (slot >= CONTENT_END) {
                            break;
                        }
                        setSlot(
                                container,
                                actions,
                                slot,
                                iconFor(itemId, !unlocked && session.mode().isSurvival()),
                                openItem(itemId));
                        slot++;
                    }
                }));
    }

    private static void populateItem(
            GuideBookSession session,
            SimpleContainer container,
            List<BiPredicate<GuideBookSession, ServerPlayer>> actions) {
        createHeader(session, container, actions, true);
        session.focusId().ifPresent(itemId -> {
            Optional<String> wiki = Slimefun.api()
                    .items()
                    .get(itemId)
                    .flatMap(SlimefunItem::wikiUrl);
            if (wiki.isPresent()) {
                setSlot(
                        container,
                        actions,
                        8,
                        named(Items.KNOWLEDGE_BOOK, "Wiki — click for URL"),
                        showWiki(wiki.get()));
            }
            List<SlimefunRecipe> recipes = Slimefun.api().recipes().byResult(itemId);
            if (recipes.isEmpty()) {
                populateVanillaFallback(session, container, actions, itemId);
                return;
            }
            int index = Math.min(session.recipeIndex(), recipes.size() - 1);
            SlimefunRecipe recipe = recipes.get(index);
            List<RecipeIngredient> ingredients = recipe.ingredients();
            placeIngredientGrid(session, container, actions, ingredients);
            setSlot(
                    container,
                    actions,
                    10,
                    named(Items.CRAFTING_TABLE, "Recipe type: " + recipe.type().id()),
                    none());
            setSlot(container, actions, 16, iconFor(itemId, false), none());
            addRecipePager(session, container, actions, recipes.size(), index);
            maybeAddChoiceCycle(session, container, actions, ingredients);
        });
    }

    private static void populateVanillaFallback(
            GuideBookSession session,
            SimpleContainer container,
            List<BiPredicate<GuideBookSession, ServerPlayer>> actions,
            SlimefunItemId itemId) {
        setSlot(container, actions, 16, iconFor(itemId, false), none());
        setSlot(
                container,
                actions,
                10,
                named(Items.CRAFTING_TABLE, "Vanilla crafting recipe"),
                none());
        // Vanilla lookup needs a live server player; Provider only builds menus server-side.
        // Icons resolve via LogicalItemStackBridge; empty grid until player context fills on open.
        ItemStack hint = iconFor(itemId, false);
        // Deferred: GuideBookMenu reopen with player fills via populateItemWithPlayer when available.
        // For now scan if any server level is available through the focused player's open menu path.
        setSlot(
                container,
                actions,
                31,
                named(Items.BOOK, "Click cycle / reopen to refresh vanilla choices"),
                (s, p) -> {
                    s.bumpIngredientCycle();
                    fillVanillaFromPlayer(s, container, actions, itemId, p);
                    return true;
                });
        // Attempt immediate fill when actions already carry no player — leave placeholders.
        for (int recipeSlot : RECIPE_SLOTS) {
            setSlot(container, actions, recipeSlot, ItemStack.EMPTY, none());
        }
        // Store a reopen action that fills from player the first time they click the craft table.
        setSlot(
                container,
                actions,
                10,
                named(Items.CRAFTING_TABLE, "Vanilla crafting — click to load"),
                (s, p) -> {
                    fillVanillaFromPlayer(s, container, actions, itemId, p);
                    return true;
                });
    }

    private static void fillVanillaFromPlayer(
            GuideBookSession session,
            SimpleContainer container,
            List<BiPredicate<GuideBookSession, ServerPlayer>> actions,
            SlimefunItemId itemId,
            ServerPlayer player) {
        if (!(player.level() instanceof net.minecraft.server.level.ServerLevel serverLevel)) {
            return;
        }
        ItemStack resultHint = iconFor(itemId, false);
        List<VanillaGuideRecipes.VanillaRecipeView> vanilla =
                VanillaGuideRecipes.findCrafting(serverLevel, resultHint);
        if (vanilla.isEmpty()) {
            setSlot(
                    container,
                    actions,
                    31,
                    named(Items.BARRIER, "No Slimefun or vanilla crafting recipe"),
                    none());
            return;
        }
        int index = Math.min(session.recipeIndex(), vanilla.size() - 1);
        VanillaGuideRecipes.VanillaRecipeView view = vanilla.get(index);
        for (int i = 0; i < RECIPE_SLOTS.length; i++) {
            RecipeIngredient ingredient = i < view.grid().size() ? view.grid().get(i) : null;
            if (ingredient == null) {
                setSlot(container, actions, RECIPE_SLOTS[i], ItemStack.EMPTY, none());
            } else {
                ItemStack stack = ingredientIcon(ingredient.displayForCycle(session.ingredientCycleTick()));
                BiPredicate<GuideBookSession, ServerPlayer> action = ingredient.hasAlternatives()
                        ? (s, p) -> {
                            s.bumpIngredientCycle();
                            return true;
                        }
                        : none();
                setSlot(container, actions, RECIPE_SLOTS[i], stack, action);
            }
        }
        setSlot(container, actions, 16, view.result(), none());
        addRecipePager(session, container, actions, vanilla.size(), index);
    }

    private static void placeIngredientGrid(
            GuideBookSession session,
            SimpleContainer container,
            List<BiPredicate<GuideBookSession, ServerPlayer>> actions,
            List<RecipeIngredient> ingredients) {
        for (int i = 0; i < RECIPE_SLOTS.length; i++) {
            int recipeSlot = RECIPE_SLOTS[i];
            if (i < ingredients.size()) {
                RecipeIngredient ingredient = ingredients.get(i);
                ItemStack stack = ingredientIcon(ingredient.displayForCycle(session.ingredientCycleTick()));
                BiPredicate<GuideBookSession, ServerPlayer> action;
                if (ingredient.hasAlternatives()) {
                    action = (s, p) -> {
                        s.bumpIngredientCycle();
                        return true;
                    };
                } else {
                    action = ingredient.slimefunId()
                            .<BiPredicate<GuideBookSession, ServerPlayer>>map(GuideChestMenu::openItem)
                            .orElseGet(GuideChestMenu::none);
                }
                setSlot(container, actions, recipeSlot, stack, action);
            } else {
                setSlot(container, actions, recipeSlot, ItemStack.EMPTY, none());
            }
        }
    }

    private static void addRecipePager(
            GuideBookSession session,
            SimpleContainer container,
            List<BiPredicate<GuideBookSession, ServerPlayer>> actions,
            int total,
            int index) {
        if (total <= 1) {
            return;
        }
        setSlot(
                container,
                actions,
                28,
                named(Items.ARROW, "Prev recipe (" + (index + 1) + "/" + total + ")"),
                (s, p) -> {
                    if (index > 0) {
                        s.setRecipeIndex(index - 1);
                        return true;
                    }
                    return false;
                });
        setSlot(
                container,
                actions,
                34,
                named(Items.ARROW, "Next recipe (" + (index + 1) + "/" + total + ")"),
                (s, p) -> {
                    if (index < total - 1) {
                        s.setRecipeIndex(index + 1);
                        return true;
                    }
                    return false;
                });
    }

    private static void maybeAddChoiceCycle(
            GuideBookSession session,
            SimpleContainer container,
            List<BiPredicate<GuideBookSession, ServerPlayer>> actions,
            List<RecipeIngredient> ingredients) {
        boolean any = ingredients.stream().anyMatch(RecipeIngredient::hasAlternatives);
        if (!any) {
            return;
        }
        setSlot(
                container,
                actions,
                31,
                named(Items.CLOCK, "Cycle MaterialChoice / tags"),
                (s, p) -> {
                    s.bumpIngredientCycle();
                    return true;
                });
    }

    private static void populateSearch(
            GuideBookSession session,
            SimpleContainer container,
            List<BiPredicate<GuideBookSession, ServerPlayer>> actions) {
        createHeader(session, container, actions, true);
        List<SlimefunItemId> matches = session.searchItemIds(Slimefun.api().items().all());
        List<SlimefunItemId> slice = session.pageSlice(matches);
        int slot = CONTENT_START;
        for (SlimefunItemId itemId : slice) {
            if (slot >= CONTENT_END) {
                break;
            }
            placeItemTile(session, container, actions, slot, itemId);
            slot++;
        }
        addPagination(session, container, actions, matches.size());
    }

    private static void populateSettings(
            GuideBookSession session,
            SimpleContainer container,
            List<BiPredicate<GuideBookSession, ServerPlayer>> actions) {
        createHeader(session, container, actions, true);
        setSlot(
                container,
                actions,
                19,
                named(
                        session.mode().isCheat() ? Items.COMMAND_BLOCK : Items.WRITABLE_BOOK,
                        "Mode: " + session.mode().token() + " (click to toggle)"),
                (s, p) -> {
                    if (s.mode().isSurvival()) {
                        if (!canCheat(p)) {
                            p.sendSystemMessage(Component.literal("§cNo permission for cheat guide."));
                            return false;
                        }
                        s.setMode(GuideMode.CHEAT);
                    } else {
                        s.setMode(GuideMode.SURVIVAL);
                    }
                    return true;
                });
        setSlot(
                container,
                actions,
                21,
                named(
                        session.learningAnimation() ? Items.GLOWSTONE_DUST : Items.GUNPOWDER,
                        tr(
                                session,
                                session.learningAnimation()
                                        ? GuideKeys.LEARNING_ON
                                        : GuideKeys.LEARNING_OFF)),
                (s, p) -> {
                    s.setLearningAnimation(!s.learningAnimation());
                    return true;
                });
        setSlot(
                container,
                actions,
                23,
                named(
                        session.fireworks() ? Items.FIREWORK_ROCKET : Items.FIREWORK_STAR,
                        tr(
                                session,
                                session.fireworks()
                                        ? GuideKeys.FIREWORKS_ON
                                        : GuideKeys.FIREWORKS_OFF)),
                (s, p) -> {
                    s.setFireworks(!s.fireworks());
                    return true;
                });
        setSlot(
                container,
                actions,
                25,
                named(Items.EXPERIENCE_BOTTLE, tr(session, GuideKeys.BROWSE_RESEARCHES)),
                (s, p) -> {
                    s.openResearchList();
                    return true;
                });
        setSlot(
                container,
                actions,
                28,
                named(Items.PLAYER_HEAD, tr(session, GuideKeys.CONTRIBUTORS)),
                (s, p) -> {
                    s.openContributors();
                    return true;
                });
        setSlot(
                container,
                actions,
                30,
                named(Items.PAPER, tr(session, GuideKeys.LANGUAGES)),
                (s, p) -> {
                    s.openLanguages();
                    return true;
                });
    }

    private static void populateContributors(
            GuideBookSession session,
            SimpleContainer container,
            List<BiPredicate<GuideBookSession, ServerPlayer>> actions) {
        createHeader(session, container, actions, true);
        String[] credits = {
            "TheBusyBiscuit — Slimefun4",
            "Slimefun4 contributors",
            "ImAZEre — NeoForge port",
            "Cursor agents — fidelity work"
        };
        int slot = CONTENT_START;
        for (String credit : credits) {
            if (slot >= CONTENT_END) {
                break;
            }
            setSlot(container, actions, slot, named(Items.NAME_TAG, credit), none());
            slot++;
        }
    }

    private static void populateLanguages(
            GuideBookSession session,
            SimpleContainer container,
            List<BiPredicate<GuideBookSession, ServerPlayer>> actions) {
        createHeader(session, container, actions, true);
        LanguagePackRegistry languages = languageRegistry();
        int slot = CONTENT_START;
        for (LanguagePack pack : languages.list()) {
            if (slot >= CONTENT_END) {
                break;
            }
            boolean active = pack.code().equals(session.languageCode());
            String label = pack.displayName()
                    + " ("
                    + pack.code()
                    + ")"
                    + (active ? tr(session, GuideKeys.LANGUAGES_ACTIVE) : "");
            setSlot(
                    container,
                    actions,
                    slot,
                    named(active ? Items.BOOK : Items.WRITABLE_BOOK, label),
                    (s, p) -> {
                        s.setLanguageCode(pack.code());
                        return true;
                    });
            slot++;
        }
        if (slot < CONTENT_END) {
            setSlot(
                    container,
                    actions,
                    slot,
                    named(Items.PAPER, tr(session, GuideKeys.LANGUAGES_HINT)),
                    none());
        }
    }

    private static void createHeader(
            GuideBookSession session,
            SimpleContainer container,
            List<BiPredicate<GuideBookSession, ServerPlayer>> actions,
            boolean withBack) {
        for (int i = 0; i < 9; i++) {
            setSlot(container, actions, i, named(Items.STAINED_GLASS_PANE.pick(DyeColor.GRAY), " "), none());
        }
        for (int i = 45; i < SIZE; i++) {
            setSlot(container, actions, i, named(Items.STAINED_GLASS_PANE.pick(DyeColor.GRAY), " "), none());
        }
        if (withBack) {
            setSlot(
                    container,
                    actions,
                    0,
                    named(Items.ENCHANTED_BOOK, tr(session, GuideKeys.BACK)),
                    back());
        }
        if (session.mode().isSurvival()) {
            setSlot(
                    container,
                    actions,
                    1,
                    named(Items.COMPARATOR, tr(session, GuideKeys.SETTINGS)),
                    openSettings());
        }
        setSlot(
                container,
                actions,
                7,
                named(Items.NAME_TAG, tr(session, GuideKeys.SEARCH)),
                promptSearch());
        setSlot(
                container,
                actions,
                8,
                named(Items.BED.pick(DyeColor.RED), tr(session, GuideKeys.HOME)),
                home());
    }

    private static void addPagination(
            GuideBookSession session,
            SimpleContainer container,
            List<BiPredicate<GuideBookSession, ServerPlayer>> actions,
            int total) {
        int pages = session.pageCount(total);
        int page = session.page();
        setSlot(
                container,
                actions,
                PREV_SLOT,
                named(Items.STAINED_GLASS_PANE.pick(DyeColor.LIME), "Previous (" + page + "/" + pages + ")"),
                (s, p) -> {
                    if (s.page() > 1) {
                        s.setPage(s.page() - 1);
                        return true;
                    }
                    return false;
                });
        setSlot(
                container,
                actions,
                NEXT_SLOT,
                named(Items.STAINED_GLASS_PANE.pick(DyeColor.LIME), "Next (" + page + "/" + pages + ")"),
                (s, p) -> {
                    if (s.page() < pages) {
                        s.setPage(s.page() + 1);
                        return true;
                    }
                    return false;
                });
    }

    private static void setSlot(
            SimpleContainer container,
            List<BiPredicate<GuideBookSession, ServerPlayer>> actions,
            int slot,
            ItemStack stack,
            BiPredicate<GuideBookSession, ServerPlayer> action) {
        container.setItem(slot, stack);
        actions.set(slot, action);
    }

    private static ItemStack named(net.minecraft.world.item.Item item, String name) {
        ItemStack stack = new ItemStack(item);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return stack;
    }

    private static final LanguagePackRegistry FALLBACK_LANGUAGES = new LanguagePackRegistry();

    private static LanguagePackRegistry languageRegistry() {
        return Slimefun.isLoaded() ? Slimefun.api().languages() : FALLBACK_LANGUAGES;
    }

    private static String tr(GuideBookSession session, String key) {
        return languageRegistry().translate(session.languageCode(), key);
    }

    private static ItemStack iconFor(SlimefunItemId itemId, boolean locked) {
        ItemStack stack = LogicalItemStackBridge.toItemStack(LogicalItemStack.ofSlimefun(itemId, 1));
        if (stack.isEmpty()) {
            stack = named(locked ? Items.BARRIER : Items.PAPER, itemId.toString());
        } else {
            String label = Slimefun.api()
                    .items()
                    .get(itemId)
                    .map(i -> i.getDisplayName())
                    .orElse(itemId.toString());
            stack.set(
                    DataComponents.CUSTOM_NAME,
                    Component.literal((locked ? "§c" : "§a") + label));
        }
        return stack;
    }

    private static ItemStack ingredientIcon(RecipeIngredient ingredient) {
        return ingredientIcon(ingredient.required());
    }

    private static ItemStack ingredientIcon(LogicalItemStack logical) {
        ItemStack stack = LogicalItemStackBridge.toItemStack(logical);
        if (!stack.isEmpty()) {
            return stack;
        }
        String label = logical.slimefunId()
                .map(SlimefunItemId::toString)
                .or(() -> logical.vanillaItemId())
                .orElse("?");
        return named(Items.PAPER, label + " ×" + logical.count());
    }

    private static boolean canCheat(ServerPlayer player) {
        return player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
    }

    private static BiPredicate<GuideBookSession, ServerPlayer> none() {
        return (s, p) -> false;
    }

    private static BiPredicate<GuideBookSession, ServerPlayer> back() {
        return (session, player) -> {
            if (!session.back()) {
                session.openHome();
            }
            return true;
        };
    }

    private static BiPredicate<GuideBookSession, ServerPlayer> home() {
        return (session, player) -> {
            session.openHome();
            return true;
        };
    }

    private static BiPredicate<GuideBookSession, ServerPlayer> openSettings() {
        return (session, player) -> {
            session.openSettings();
            return true;
        };
    }

    private static BiPredicate<GuideBookSession, ServerPlayer> promptSearch() {
        return (session, player) -> {
            player.closeContainer();
            GuideSearchPrompt.await(player.getUUID());
            player.sendSystemMessage(
                    Component.literal("§aType your search term in chat (or §e/slimefun search <term>§a)."));
            return false;
        };
    }

    private static BiPredicate<GuideBookSession, ServerPlayer> unlockFocused() {
        return (session, player) -> {
            int spent = session.unlockFocused(player.experienceLevel);
            if (spent > 0) {
                player.giveExperienceLevels(-spent);
                playUnlockFeedback(session, player, spent);
            } else {
                player.sendSystemMessage(Component.literal("§cNot enough XP or already unlocked."));
            }
            return true;
        };
    }

    private static BiPredicate<GuideBookSession, ServerPlayer> unlockItem(SlimefunItemId itemId) {
        return (session, player) -> {
            int spent = session.unlockItem(itemId, player.experienceLevel);
            if (spent > 0) {
                player.giveExperienceLevels(-spent);
                playUnlockFeedback(session, player, spent);
            } else {
                player.sendSystemMessage(Component.literal("§cNot enough XP or already unlocked."));
            }
            return true;
        };
    }

    private static void playUnlockFeedback(GuideBookSession session, ServerPlayer player, int spent) {
        if (session.learningAnimation()) {
            player.sendSystemMessage(Component.literal("§eLearning... 0%"));
            player.sendSystemMessage(Component.literal("§eLearning... 44%"));
            player.sendSystemMessage(Component.literal("§eLearning... 92%"));
        }
        player.sendSystemMessage(Component.literal("§aResearch unlocked (−" + spent + " levels)."));
        if (session.fireworks()) {
            ItemStack firework = new ItemStack(Items.FIREWORK_ROCKET);
            net.minecraft.world.entity.projectile.FireworkRocketEntity rocket =
                    new net.minecraft.world.entity.projectile.FireworkRocketEntity(
                            player.level(), player.getX(), player.getY() + 1.0, player.getZ(), firework);
            player.level().addFreshEntity(rocket);
        }
    }

    private static BiPredicate<GuideBookSession, ServerPlayer> showWiki(String url) {
        return (session, player) -> {
            player.closeContainer();
            player.sendSystemMessage(Component.literal("§aWiki: §f" + url));
            return false;
        };
    }

    private static BiPredicate<GuideBookSession, ServerPlayer> openGroup(SlimefunItemId id) {
        return (session, player) -> {
            session.openGroup(id);
            return true;
        };
    }

    private static BiPredicate<GuideBookSession, ServerPlayer> openResearch(SlimefunItemId id) {
        return (session, player) -> {
            session.openResearch(id);
            return true;
        };
    }

    private static BiPredicate<GuideBookSession, ServerPlayer> openItem(SlimefunItemId id) {
        return (session, player) -> {
            session.openItem(id);
            return true;
        };
    }

    private static BiPredicate<GuideBookSession, ServerPlayer> cheatGive(SlimefunItemId id) {
        return (session, player) -> {
            if (!canCheat(player)) {
                player.sendSystemMessage(Component.literal("§cNo permission for cheat guide."));
                return false;
            }
            ItemStack stack = iconFor(id, false);
            if (stack.isEmpty()) {
                player.sendSystemMessage(Component.literal("§cCannot spawn unbound item: " + id));
                return false;
            }
            if (!player.getInventory().add(stack.copy())) {
                player.drop(stack.copy(), false, Prediction.PREDICTED);
            }
            player.sendSystemMessage(Component.literal("§aGave " + id));
            return false;
        };
    }
}
