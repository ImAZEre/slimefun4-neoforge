package io.github.imazere.slimefun.bridge.gadget;

import java.util.Optional;
import java.util.UUID;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.catalog.gameplay.BackpackSpec;
import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.bridge.inventory.LogicalItemStackBridge;
import io.github.imazere.slimefun.bridge.inventory.MachineChestMenu;
import io.github.imazere.slimefun.bridge.inventory.MachineInventory;
import io.github.imazere.slimefun.registry.ModDataComponents;

/**
 * Opens sized backpack GUIs / ender chest on right-click (upstream {@code SlimefunBackpack} /
 * {@code EnderBackpack}).
 */
@EventBusSubscriber(modid = Slimefun.MOD_ID)
public final class BackpackGameEvents {
    private static final SlimefunItemId ENDER_BACKPACK =
            SlimefunItemId.parse("slimefun:ender_backpack");

    private BackpackGameEvents() {}

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (tryOpen(player, event.getItemStack())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (tryOpen(player, event.getItemStack())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        Slimefun.api().backpacks().saveAll();
    }

    private static boolean tryOpen(Player player, ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        Optional<SlimefunItemId> id = LogicalItemStackBridge.fromItemStack(stack).slimefunId();
        if (id.isEmpty()) {
            return false;
        }
        if (ENDER_BACKPACK.equals(id.get())) {
            player.openMenu(new SimpleMenuProvider(
                    (containerId, playerInventory, p) -> ChestMenu.threeRows(
                            containerId, playerInventory, player.getEnderChestInventory()),
                    Component.translatable("container.enderchest")));
            return true;
        }
        if (!BackpackSpec.isBackpack(id.get())) {
            return false;
        }
        BackpackSpec spec = BackpackSpec.get(id.get()).orElseThrow();
        UUID backpackId = ensureBackpackId(stack);
        BlockMenu menu = Slimefun.api().backpacks().openOrCreate(backpackId, id.get());
        MachineInventory inventory = new MachineInventory(menu);
        int rows = spec.rows();
        MenuType<ChestMenu> type = switch (rows) {
            case 1 -> MenuType.GENERIC_9x1;
            case 2 -> MenuType.GENERIC_9x2;
            case 3 -> MenuType.GENERIC_9x3;
            case 4 -> MenuType.GENERIC_9x4;
            case 5 -> MenuType.GENERIC_9x5;
            case 6 -> MenuType.GENERIC_9x6;
            default -> MenuType.GENERIC_9x3;
        };
        player.openMenu(new SimpleMenuProvider(
                (containerId, playerInventory, p) -> new MachineChestMenu(
                        type,
                        containerId,
                        playerInventory,
                        inventory,
                        rows,
                        () -> {
                            inventory.pullFromContainer();
                            Slimefun.api().backpacks().save(backpackId);
                        }),
                Component.literal(menu.preset().title())));
        return true;
    }

    static UUID ensureBackpackId(ItemStack stack) {
        String existing = stack.get(ModDataComponents.BACKPACK_ID.get());
        if (existing != null && !existing.isBlank()) {
            try {
                return UUID.fromString(existing);
            } catch (IllegalArgumentException ignored) {
                // Fall through and mint a new id.
            }
        }
        UUID id = UUID.randomUUID();
        stack.set(ModDataComponents.BACKPACK_ID.get(), id.toString());
        return id;
    }

}
