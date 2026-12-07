package io.github.imazere.slimefun.bridge.gadget;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.decoration.ArmorStand;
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
 * Hologram projector editor + world ArmorStand nameplate UX (upstream HologramProjector).
 */
@EventBusSubscriber(modid = Slimefun.MOD_ID)
public final class HologramGameEvents {
    private static final Map<String, UUID> STANDS = new ConcurrentHashMap<>();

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
        syncWorldDisplay((ServerLevel) level, event.getPos(), hologram);
        openEditor(player, (ServerLevel) level, event.getPos(), hologram);
        event.setCanceled(true);
    }

    /** Spawns or updates the floating nameplate for a hologram projector. */
    public static void syncWorldDisplay(ServerLevel level, BlockPos pos, HologramProjectorLogic hologram) {
        String key = hologram.locationKey();
        double x = pos.getX() + 0.5d;
        double y = pos.getY() + 1.0d + hologram.offset();
        double z = pos.getZ() + 0.5d;
        UUID existing = STANDS.get(key);
        ArmorStand stand = null;
        if (existing != null) {
            Entity entity = level.getEntity(existing);
            if (entity instanceof ArmorStand found) {
                stand = found;
            }
        }
        if (stand == null) {
            stand = new ArmorStand(EntityTypes.ARMOR_STAND, level);
            stand.setInvisible(true);
            stand.setNoGravity(true);
            stand.setNoBasePlate(true);
            stand.setShowArms(false);
            stand.setCustomNameVisible(true);
            stand.setPos(x, y, z);
            level.addFreshEntity(stand);
            STANDS.put(key, stand.getUUID());
        } else {
            stand.setPos(x, y, z);
        }
        stand.setCustomName(Component.literal(hologram.text()));
        stand.setCustomNameVisible(true);
        hologram.clearDirty();
    }

    public static void removeWorldDisplay(ServerLevel level, HologramProjectorLogic hologram) {
        UUID id = STANDS.remove(hologram.locationKey());
        if (id == null) {
            return;
        }
        Entity entity = level.getEntity(id);
        if (entity != null) {
            entity.discard();
        }
    }

    private static void openEditor(
            ServerPlayer player, ServerLevel level, BlockPos pos, HologramProjectorLogic hologram) {
        SimpleContainer container = new SimpleContainer(9);
        refresh(container, hologram);
        player.openMenu(new SimpleMenuProvider(
                (id, inv, p) -> new ChestMenu(MenuType.GENERIC_9x1, id, inv, container, 1) {
                    @Override
                    public void clicked(int slotId, int button, ContainerInput input, Player clicker) {
                        if (slotId == 0) {
                            String next = switch (hologram.text()) {
                                case HologramProjectorLogic.DEFAULT_TEXT -> "Slimefun";
                                case "Slimefun" -> "Welcome";
                                default -> HologramProjectorLogic.DEFAULT_TEXT;
                            };
                            hologram.setText(next);
                            refresh(container, hologram);
                            syncWorldDisplay(level, pos, hologram);
                            return;
                        }
                        if (slotId == 1) {
                            hologram.adjustOffset(button == 1 ? -0.1d : 0.1d);
                            refresh(container, hologram);
                            syncWorldDisplay(level, pos, hologram);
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
