package io.github.imazere.slimefun.bridge.guide;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.BiPredicate;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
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
import io.github.imazere.slimefun.api.guide.ItemGroup;
import io.github.imazere.slimefun.api.guide.Research;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.bridge.inventory.LogicalItemStackBridge;

/**
 * Opens the Slimefun guide using the dedicated {@link GuideBookMenu} + custom client Screen.
 */
public final class GuideChestMenu {
    private static final int SIZE = GuideBookMenu.SIZE;

    private GuideChestMenu() {}

    public static GuideBookSession openSession(ServerPlayer player) {
        Objects.requireNonNull(player, "player");
        GuideBookSession session = GuideSessionTracker.getOrCreate(player);
        session.openHome();
        return session;
    }

    public static void open(ServerPlayer player) {
        open(player, openSession(player));
    }

    public static void open(ServerPlayer player, GuideBookSession session) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(session, "session");
        GuideSessionTracker.put(player, session);
        player.openMenu(new Provider(session));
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
            return new GuideBookMenu(containerId, playerInventory, container, session, actions);
        }
    }

    private static String titleFor(GuideBookSession session) {
        return switch (session.pageType()) {
            case HOME -> "Slimefun Guide";
            case GROUP_LIST -> "Item Groups";
            case GROUP -> "Group: " + session.focusId().map(Object::toString).orElse("?");
            case RESEARCH_LIST -> "Researches";
            case RESEARCH -> "Research: " + session.focusId().map(Object::toString).orElse("?");
            case ITEM -> "Item: " + session.focusId().map(Object::toString).orElse("?");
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
        setNav(container, actions);

        switch (session.pageType()) {
            case HOME -> {
                setSlot(container, actions, 20, named(Items.CHEST, "Item Groups"), openGroups());
                setSlot(
                        container,
                        actions,
                        24,
                        named(Items.EXPERIENCE_BOTTLE, "Researches"),
                        openResearches());
            }
            case GROUP_LIST -> {
                int slot = 9;
                for (ItemGroup group : session.visibleGroups()) {
                    if (slot >= SIZE - 9) {
                        break;
                    }
                    setSlot(
                            container,
                            actions,
                            slot,
                            named(Items.BOOK, group.displayName()),
                            openGroup(group.id()));
                    slot++;
                }
            }
            case GROUP -> session.focusId().ifPresent(groupId -> {
                Slimefun.api()
                        .guide()
                        .itemGroups()
                        .get(groupId)
                        .ifPresent(group -> {
                            int slot = 9;
                            for (SlimefunItemId itemId : group.items()) {
                                if (slot >= SIZE - 9) {
                                    break;
                                }
                                boolean locked = !session.canAccessItem(itemId);
                                ItemStack stack = iconFor(itemId, locked);
                                setSlot(
                                        container,
                                        actions,
                                        slot,
                                        stack,
                                        locked ? none() : openItem(itemId));
                                slot++;
                            }
                        });
            });
            case RESEARCH_LIST -> {
                int slot = 9;
                for (Research research : session.visibleResearches()) {
                    if (slot >= SIZE - 9) {
                        break;
                    }
                    boolean unlocked = session.isResearchUnlocked(research.id());
                    ItemStack stack = named(
                            unlocked ? Items.DYE.lime() : Items.DYE.gray(),
                            research.displayName() + " (cost " + research.cost() + ")");
                    setSlot(container, actions, slot, stack, openResearch(research.id()));
                    slot++;
                }
            }
            case RESEARCH -> session.focusId().ifPresent(researchId -> {
                Slimefun.api()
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
                                if (slot >= SIZE - 9) {
                                    break;
                                }
                                setSlot(
                                        container,
                                        actions,
                                        slot,
                                        iconFor(itemId, !unlocked),
                                        openItem(itemId));
                                slot++;
                            }
                        });
            });
            case ITEM -> session.focusId().ifPresent(itemId -> {
                boolean locked = !session.canAccessItem(itemId);
                setSlot(container, actions, 22, iconFor(itemId, locked), none());
            });
        }
    }

    private static void setNav(
            SimpleContainer container, List<BiPredicate<GuideBookSession, ServerPlayer>> actions) {
        setSlot(container, actions, 0, named(Items.ARROW, "Back"), back());
        setSlot(container, actions, 8, named(Items.BED.pick(DyeColor.RED), "Home"), home());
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
        stack.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, Component.literal(name));
        return stack;
    }

    private static ItemStack iconFor(SlimefunItemId itemId, boolean locked) {
        ItemStack stack = LogicalItemStackBridge.toItemStack(LogicalItemStack.ofSlimefun(itemId, 1));
        if (stack.isEmpty()) {
            stack = named(locked ? Items.BARRIER : Items.PAPER, itemId.toString());
        } else {
            stack.set(
                    net.minecraft.core.component.DataComponents.CUSTOM_NAME,
                    Component.literal((locked ? "§c" : "§a") + itemId));
        }
        return stack;
    }

    private static BiPredicate<GuideBookSession, ServerPlayer> none() {
        return (s, p) -> false;
    }

    private static BiPredicate<GuideBookSession, ServerPlayer> back() {
        return (session, player) -> {
            session.back();
            return true;
        };
    }

    private static BiPredicate<GuideBookSession, ServerPlayer> home() {
        return (session, player) -> {
            session.openHome();
            return true;
        };
    }

    private static BiPredicate<GuideBookSession, ServerPlayer> openGroups() {
        return (session, player) -> {
            session.openGroupList();
            return true;
        };
    }

    private static BiPredicate<GuideBookSession, ServerPlayer> openResearches() {
        return (session, player) -> {
            session.openResearchList();
            return true;
        };
    }

    private static BiPredicate<GuideBookSession, ServerPlayer> unlockFocused() {
        return (session, player) -> {
            int spent = session.unlockFocused(player.experienceLevel);
            if (spent > 0) {
                player.giveExperienceLevels(-spent);
            }
            return true;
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
}
