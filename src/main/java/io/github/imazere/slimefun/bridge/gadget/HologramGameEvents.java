package io.github.imazere.slimefun.bridge.gadget;

import java.util.Optional;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.catalog.gameplay.HologramProjectorLogic;
import io.github.imazere.slimefun.api.machine.PlacedMachine;
import io.github.imazere.slimefun.api.tick.TickingMachine;
import io.github.imazere.slimefun.bridge.machine.MachineBlockEntity;

/**
 * Hologram projector editor UX (text + offset), upstream {@code HologramProjector}.
 */
@EventBusSubscriber(modid = Slimefun.MOD_ID)
public final class HologramGameEvents {
    private HologramGameEvents() {}

    @SubscribeEvent
    public static void onRightClick(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        Level level = event.getLevel();
        if (level.isClientSide()) {
            return;
        }
        BlockEntity be = level.getBlockEntity(event.getPos());
        if (!(be instanceof MachineBlockEntity machine)) {
            return;
        }
        machine.ensureAttached();
        Optional<PlacedMachine> placed = machine.placed();
        if (placed.isEmpty()) {
            return;
        }
        Optional<TickingMachine> logic = placed.get().logic();
        if (logic.isEmpty() || !(logic.get() instanceof HologramProjectorLogic hologram)) {
            return;
        }
        openEditor(player, hologram);
        event.setCanceled(true);
    }

    private static void openEditor(ServerPlayer player, HologramProjectorLogic hologram) {
        SimpleContainer container = new SimpleContainer(9);
        refresh(container, hologram);
        player.openMenu(new SimpleMenuProvider(
                (id, inv, p) -> new ChestMenu(MenuType.GENERIC_9x1, id, inv, container, 1) {
                    @Override
                    public void clicked(int slotId, int button, ContainerInput input, Player clicker) {
                        if (slotId == 0) {
                            // Cycle a few preset lines (chat-input residual without larger UX).
                            String next = switch (hologram.text()) {
                                case HologramProjectorLogic.DEFAULT_TEXT -> "Slimefun";
                                case "Slimefun" -> "Welcome";
                                default -> HologramProjectorLogic.DEFAULT_TEXT;
                            };
                            hologram.setText(next);
                            refresh(container, hologram);
                            return;
                        }
                        if (slotId == 1) {
                            hologram.adjustOffset(button == 1 ? -0.1d : 0.1d);
                            refresh(container, hologram);
                            return;
                        }
                        super.clicked(slotId, button, input, clicker);
                    }
                },
                Component.literal("Hologram Projector")));
    }

    private static void refresh(SimpleContainer container, HologramProjectorLogic hologram) {
        ItemStack text = new ItemStack(Items.NAME_TAG);
        text.set(
                net.minecraft.core.component.DataComponents.CUSTOM_NAME,
                Component.literal("Text: " + hologram.text()));
        container.setItem(0, text);
        ItemStack offset = new ItemStack(Items.CLOCK);
        offset.set(
                net.minecraft.core.component.DataComponents.CUSTOM_NAME,
                Component.literal("Offset: " + hologram.offset()));
        container.setItem(1, offset);
    }
}
