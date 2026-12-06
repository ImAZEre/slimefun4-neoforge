package io.github.imazere.slimefun.bridge.guide;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.BiPredicate;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import org.jspecify.annotations.Nullable;

import io.github.imazere.slimefun.api.guide.GuideBookSession;
import io.github.imazere.slimefun.registry.ModMenuTypes;

/**
 * Dedicated guide container (not a vanilla chest menu) so a custom client {@code Screen} can be
 * registered via {@link ModMenuTypes#GUIDE}.
 */
public final class GuideBookMenu extends AbstractContainerMenu {
    public static final int ROWS = 6;
    public static final int SIZE = ROWS * 9;

    private final SimpleContainer guideContainer;
    private final @Nullable GuideBookSession session;
    private final List<BiPredicate<GuideBookSession, ServerPlayer>> actions;

    public GuideBookMenu(
            int containerId,
            Inventory playerInventory,
            SimpleContainer guideContainer,
            @Nullable GuideBookSession session,
            List<BiPredicate<GuideBookSession, ServerPlayer>> actions) {
        super(ModMenuTypes.GUIDE.get(), containerId);
        this.guideContainer = Objects.requireNonNull(guideContainer, "guideContainer");
        this.session = session;
        this.actions = List.copyOf(Objects.requireNonNull(actions, "actions"));
        for (int row = 0; row < ROWS; row++) {
            for (int col = 0; col < 9; col++) {
                int index = col + row * 9;
                addSlot(new Slot(guideContainer, index, 8 + col * 18, 18 + row * 18) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return false;
                    }
                });
            }
        }
        int playerInvY = 18 + ROWS * 18 + 14;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, playerInvY + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInventory, col, 8 + col * 18, playerInvY + 58));
        }
    }

    public static GuideBookMenu fromNetwork(
            int containerId, Inventory playerInventory, RegistryFriendlyByteBuf buf) {
        SimpleContainer container = new SimpleContainer(SIZE);
        List<BiPredicate<GuideBookSession, ServerPlayer>> none = new ArrayList<>(SIZE);
        for (int i = 0; i < SIZE; i++) {
            none.add((s, p) -> false);
        }
        return new GuideBookMenu(containerId, playerInventory, container, null, none);
    }

    public SimpleContainer guideContainer() {
        return guideContainer;
    }

    @Override
    public void clicked(int slotId, int button, ContainerInput containerInput, Player player) {
        if (session != null
                && slotId >= 0
                && slotId < SIZE
                && player instanceof ServerPlayer serverPlayer) {
            BiPredicate<GuideBookSession, ServerPlayer> action = actions.get(slotId);
            if (action.test(session, serverPlayer)) {
                GuideChestMenu.reopen(serverPlayer, session);
                return;
            }
            return;
        }
        if (slotId >= 0 && slotId < SIZE) {
            return;
        }
        super.clicked(slotId, button, containerInput, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }
}
