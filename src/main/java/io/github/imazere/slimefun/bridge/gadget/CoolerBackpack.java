package io.github.imazere.slimefun.bridge.gadget;

import java.util.UUID;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.bridge.inventory.MachineChestMenu;
import io.github.imazere.slimefun.bridge.inventory.MachineInventory;
import io.github.imazere.slimefun.registry.ModDataComponents;

/** Juice-only 9-slot cooler storage (upstream portable beverage backpack). */
final class CoolerBackpack {
    private static final SlimefunItemId COOLER = SlimefunItemId.parse("slimefun:cooler");

    private CoolerBackpack() {}

    static void open(ServerPlayer player, ItemStack coolerStack) {
        UUID backpackId = BackpackGameEvents.ensureBackpackId(coolerStack);
        var menu = Slimefun.api().backpacks().openOrCreate(backpackId, COOLER);
        MachineInventory inventory = new MachineInventory(menu);
        player.openMenu(new SimpleMenuProvider(
                (containerId, playerInventory, p) -> new MachineChestMenu(
                        MenuType.GENERIC_9x1, containerId, playerInventory, inventory, 1),
                Component.literal("Cooler")));
    }

    static boolean isJuiceOnly(SlimefunItemId id) {
        return id.path().endsWith("_juice");
    }
}