package io.github.imazere.slimefun.bridge.guide;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import org.jspecify.annotations.Nullable;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.guide.GuideBookSession;
import io.github.imazere.slimefun.api.guide.GuidePageType;
import io.github.imazere.slimefun.api.guide.ItemGroup;
import io.github.imazere.slimefun.api.guide.Research;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.bridge.inventory.LogicalItemStackBridge;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;

/**
 * Chest-rendered guide book driven by {@link GuideBookSession}.
 */
public final class GuideChestMenu {
    private static final int ROWS = 6;
    private static final int SIZE = ROWS * 9;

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
            List<SlotAction> actions = new ArrayList<>(SIZE);
            for (int i = 0; i < SIZE; i++) {
                actions.add(SlotAction.NONE);
            }
            populate(session, container, actions);
            return new GuideMenu(containerId, playerInventory, container, session, actions);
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
            GuideBookSession session, SimpleContainer container, List<SlotAction> actions) {
        container.clearContent();
        for (int i = 0; i < actions.size(); i++) {
            actions.set(i, SlotAction.NONE);
        }
        setNav(container, actions);

        switch (session.pageType()) {
            case HOME -> {
                setSlot(container, actions, 20, named(Items.CHEST, "Item Groups"), SlotAction.OPEN_GROUPS);
                setSlot(
                        container,
                        actions,
                        24,
                        named(Items.EXPERIENCE_BOTTLE, "Researches"),
                        SlotAction.OPEN_RESEARCHES);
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
                            SlotAction.openGroup(group.id()));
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
                                        locked ? SlotAction.NONE : SlotAction.openItem(itemId));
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
                    setSlot(
                            container,
                            actions,
                            slot,
                            stack,
                            SlotAction.openResearch(research.id()));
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
                                    unlocked ? SlotAction.NONE : SlotAction.UNLOCK_FOCUSED);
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
                                        SlotAction.openItem(itemId));
                                slot++;
                            }
                        });
            });
            case ITEM -> session.focusId().ifPresent(itemId -> {
                boolean locked = !session.canAccessItem(itemId);
                setSlot(container, actions, 22, iconFor(itemId, locked), SlotAction.NONE);
            });
        }
    }

    private static void setNav(SimpleContainer container, List<SlotAction> actions) {
        setSlot(container, actions, 0, named(Items.ARROW, "Back"), SlotAction.BACK);
        setSlot(container, actions, 8, named(Items.BED.pick(DyeColor.RED), "Home"), SlotAction.HOME);
    }

    private static void setSlot(
            SimpleContainer container, List<SlotAction> actions, int slot, ItemStack stack, SlotAction action) {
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

    private static final class GuideMenu extends ChestMenu {
        private final GuideBookSession session;
        private final List<SlotAction> actions;
        private final SimpleContainer guideContainer;

        private GuideMenu(
                int containerId,
                Inventory playerInventory,
                SimpleContainer container,
                GuideBookSession session,
                List<SlotAction> actions) {
            super(MenuType.GENERIC_9x6, containerId, playerInventory, container, ROWS);
            this.session = session;
            this.actions = actions;
            this.guideContainer = container;
        }

        @Override
        public void clicked(int slotId, int button, ContainerInput containerInput, Player player) {
            if (slotId >= 0 && slotId < SIZE && player instanceof ServerPlayer serverPlayer) {
                SlotAction action = actions.get(slotId);
                if (action.handle(session, serverPlayer)) {
                    populate(session, guideContainer, actions);
                    serverPlayer.openMenu(new Provider(session));
                    return;
                }
            }
            // Guide slots are display-only; ignore shift/drag into them.
            if (slotId >= 0 && slotId < SIZE) {
                return;
            }
            super.clicked(slotId, button, containerInput, player);
        }
    }

    @FunctionalInterface
    private interface SlotAction {
        SlotAction NONE = (session, player) -> false;
        SlotAction BACK = (session, player) -> {
            session.back();
            return true;
        };
        SlotAction HOME = (session, player) -> {
            session.openHome();
            return true;
        };
        SlotAction OPEN_GROUPS = (session, player) -> {
            session.openGroupList();
            return true;
        };
        SlotAction OPEN_RESEARCHES = (session, player) -> {
            session.openResearchList();
            return true;
        };
        SlotAction UNLOCK_FOCUSED = (session, player) -> {
            int spent = session.unlockFocused(player.experienceLevel);
            if (spent > 0) {
                player.giveExperienceLevels(-spent);
            }
            return true;
        };

        boolean handle(GuideBookSession session, ServerPlayer player);

        static SlotAction openGroup(SlimefunItemId id) {
            return (session, player) -> {
                session.openGroup(id);
                return true;
            };
        }

        static SlotAction openResearch(SlimefunItemId id) {
            return (session, player) -> {
                session.openResearch(id);
                return true;
            };
        }

        static SlotAction openItem(SlimefunItemId id) {
            return (session, player) -> {
                session.openItem(id);
                return true;
            };
        }
    }
}
