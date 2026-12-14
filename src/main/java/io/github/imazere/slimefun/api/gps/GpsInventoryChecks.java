package io.github.imazere.slimefun.api.gps;

import java.util.Objects;
import java.util.Optional;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.bridge.inventory.LogicalItemStackBridge;

/** Inventory probes for GPS gadgets (testable without NeoForge events). */
public final class GpsInventoryChecks {
    public static final SlimefunItemId EMERGENCY_TRANSMITTER =
            SlimefunItemId.parse("slimefun:gps_emergency_transmitter");

    private GpsInventoryChecks() {}

    public static boolean carriesEmergencyTransmitter(Player player) {
        Objects.requireNonNull(player, "player");
        return carriesEmergencyTransmitter(player.getInventory());
    }

    public static boolean carriesEmergencyTransmitter(Inventory inventory) {
        Objects.requireNonNull(inventory, "inventory");
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            if (isEmergencyTransmitter(inventory.getItem(slot))) {
                return true;
            }
        }
        return false;
    }

    public static boolean isEmergencyTransmitter(ItemStack stack) {
        Optional<SlimefunItemId> id = LogicalItemStackBridge.fromItemStack(stack).slimefunId();
        return id.filter(EMERGENCY_TRANSMITTER::equals).isPresent();
    }
}