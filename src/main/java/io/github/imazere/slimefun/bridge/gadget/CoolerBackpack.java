package io.github.imazere.slimefun.bridge.gadget;

import java.util.UUID;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.bridge.inventory.LogicalItemStackBridge;
import io.github.imazere.slimefun.bridge.inventory.MachineChestMenu;
import io.github.imazere.slimefun.bridge.inventory.MachineInventory;
import io.github.imazere.slimefun.registry.ModDataComponents;

/** Juice-only 27-slot cooler storage (upstream portable beverage backpack). */
public final class CoolerBackpack {
    private static final SlimefunItemId COOLER = SlimefunItemId.parse("slimefun:cooler");
    private static final CoolerInventoryStore STORE = new CoolerInventoryStore();

    private CoolerBackpack() {}

    static void open(ServerPlayer player, ItemStack coolerStack) {
        UUID coolerId = BackpackGameEvents.ensureBackpackId(coolerStack);
        var menu = STORE.openOrCreate(coolerId);
        MachineInventory inventory = new MachineInventory(menu);
        player.openMenu(new SimpleMenuProvider(
                (containerId, playerInventory, p) -> new MachineChestMenu(
                        MenuType.GENERIC_9x3,
                        containerId,
                        playerInventory,
                        inventory,
                        3,
                        () -> STORE.save(coolerId),
                        CoolerBackpack::isJuiceStack),
                Component.literal("Cooler")));
    }

    static boolean isJuiceOnly(SlimefunItemId id) {
        return isBeveragePath(id.path());
    }

    static boolean isJuiceStack(ItemStack stack) {
        if (stack.isEmpty()) {
            return true;
        }
        return LogicalItemStackBridge.fromItemStack(stack)
                .slimefunId()
                .filter(id -> isBeveragePath(id.path()))
                .isPresent();
    }

    static boolean isBeveragePath(String path) {
        return path.endsWith("_juice")
                || "christmas_milk".equals(path)
                || "christmas_chocolate_milk".equals(path)
                || "christmas_egg_nog".equals(path)
                || "christmas_apple_cider".equals(path)
                || "christmas_hot_chocolate".equals(path);
    }

    static CoolerInventoryStore store() {
        return STORE;
    }
}