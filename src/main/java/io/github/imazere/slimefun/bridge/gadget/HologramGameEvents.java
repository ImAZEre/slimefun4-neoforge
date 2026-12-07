package io.github.imazere.slimefun.bridge.gadget;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Display;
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
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.catalog.gameplay.HologramProjectorLogic;
import io.github.imazere.slimefun.api.machine.PlacedMachine;
import io.github.imazere.slimefun.api.tick.TickingMachine;
import io.github.imazere.slimefun.bridge.machine.MachineBlockEntity;

/**
 * Hologram projector editor + world display UX (upstream HologramProjector).
 *
 * <p>Prefers {@link Display.TextDisplay}. Mojang keeps {@code TextDisplay#setText} private in MC
 * 26.3, so text / billboard / see-through flags are applied through the public
 * {@link Entity#load(net.minecraft.world.level.storage.ValueInput)} + {@code text} NBT path
 * ({@link Display.TextDisplay#TAG_TEXT}). If TextDisplay spawn/load fails, falls back to an
 * invisible {@link ArmorStand} custom-name plate (documented residual).
 */
@EventBusSubscriber(modid = Slimefun.MOD_ID)
public final class HologramGameEvents {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Map<String, UUID> DISPLAYS = new ConcurrentHashMap<>();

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

    /** Spawns or updates the floating TextDisplay (ArmorStand fallback) for a hologram projector. */
    public static void syncWorldDisplay(ServerLevel level, BlockPos pos, HologramProjectorLogic hologram) {
        String key = hologram.locationKey();
        double x = pos.getX() + 0.5d;
        double y = pos.getY() + 1.0d + hologram.offset();
        double z = pos.getZ() + 0.5d;
        UUID existing = DISPLAYS.get(key);
        Entity entity = existing == null ? null : level.getEntity(existing);
        if (entity instanceof Display.TextDisplay textDisplay) {
            applyTextDisplayNbt(level, textDisplay, hologram.text(), x, y, z);
            hologram.clearDirty();
            return;
        }
        if (entity instanceof ArmorStand stand) {
            stand.setPos(x, y, z);
            stand.setCustomName(Component.literal(hologram.text()));
            stand.setCustomNameVisible(true);
            hologram.clearDirty();
            return;
        }
        if (entity != null) {
            entity.discard();
            DISPLAYS.remove(key);
        }
        Display.TextDisplay created = tryCreateTextDisplay(level, hologram.text(), x, y, z);
        if (created != null) {
            DISPLAYS.put(key, created.getUUID());
            hologram.clearDirty();
            return;
        }
        ArmorStand stand = new ArmorStand(EntityTypes.ARMOR_STAND, level);
        stand.setInvisible(true);
        stand.setNoGravity(true);
        stand.setNoBasePlate(true);
        stand.setShowArms(false);
        stand.setCustomNameVisible(true);
        stand.setPos(x, y, z);
        stand.setCustomName(Component.literal(hologram.text()));
        level.addFreshEntity(stand);
        DISPLAYS.put(key, stand.getUUID());
        hologram.clearDirty();
    }

    public static void removeWorldDisplay(ServerLevel level, HologramProjectorLogic hologram) {
        UUID id = DISPLAYS.remove(hologram.locationKey());
        if (id == null) {
            return;
        }
        Entity entity = level.getEntity(id);
        if (entity != null) {
            entity.discard();
        }
    }

    /**
     * Applies hologram text via public entity NBT load. Prefer this over reflection / AT until
     * Mojang or NeoForge exposes {@code TextDisplay#setText}.
     */
    static void applyTextDisplayNbt(
            ServerLevel level, Display.TextDisplay display, String text, double x, double y, double z) {
        try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(LOGGER)) {
            TagValueOutput output = TagValueOutput.createWithContext(reporter, level.registryAccess());
            output.store(Display.TextDisplay.TAG_TEXT, ComponentSerialization.CODEC, Component.literal(text));
            output.putString("billboard", "center");
            output.putBoolean("see_through", true);
            output.putBoolean("default_background", true);
            output.putBoolean("NoGravity", true);
            output.store("Pos", Vec3.CODEC, new Vec3(x, y, z));
            output.store("Rotation", Vec2.CODEC, Vec2.ZERO);
            output.store("UUID", UUIDUtil.CODEC, display.getUUID());
            CompoundTag tag = output.buildResult();
            display.load(TagValueInput.create(reporter, level.registryAccess(), tag));
            display.setPos(x, y, z);
        }
    }

    private static Display.TextDisplay tryCreateTextDisplay(
            ServerLevel level, String text, double x, double y, double z) {
        try {
            Display.TextDisplay display = new Display.TextDisplay(EntityTypes.TEXT_DISPLAY, level);
            applyTextDisplayNbt(level, display, text, x, y, z);
            if (!level.addFreshEntity(display)) {
                return null;
            }
            return display;
        } catch (RuntimeException ex) {
            LOGGER.debug("TextDisplay hologram unavailable; using ArmorStand fallback", ex);
            return null;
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
