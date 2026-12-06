package io.github.imazere.slimefun.bridge.gadget;

import java.util.Optional;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.catalog.gameplay.JetpackFlight;
import io.github.imazere.slimefun.api.catalog.gameplay.JetpackSpec;
import io.github.imazere.slimefun.api.item.ItemCharge;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.bridge.inventory.LogicalItemStackBridge;
import io.github.imazere.slimefun.registry.ModDataComponents;

/**
 * NeoForge crouch-to-thrust bridge for electric jetpacks (upstream {@code JetpackTask}).
 */
@EventBusSubscriber(modid = Slimefun.MOD_ID)
public final class JetpackGameEvents {
    private JetpackGameEvents() {}

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide() || !player.isShiftKeyDown()) {
            return;
        }
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (chest.isEmpty()) {
            return;
        }
        Optional<SlimefunItemId> id = LogicalItemStackBridge.fromItemStack(chest).slimefunId();
        if (id.isEmpty() || !JetpackSpec.isJetpack(id.get())) {
            return;
        }
        JetpackSpec spec = JetpackSpec.get(id.get()).orElseThrow();
        ItemCharge charge = readCharge(chest, spec.capacity());
        Optional<JetpackFlight.ThrustResult> thrust = JetpackFlight.tryThrust(id.get(), charge);
        if (thrust.isEmpty()) {
            return;
        }
        writeCharge(chest, charge);
        Vec3 look = player.getLookAngle();
        Vec3 velocity = new Vec3(
                look.x * thrust.get().lookBoost(),
                thrust.get().thrustY(),
                look.z * thrust.get().lookBoost());
        player.setDeltaMovement(velocity);
        player.fallDistance = 0f;
        player.needsSync = true;
    }

    static ItemCharge readCharge(ItemStack stack, float capacity) {
        Float stored = stack.get(ModDataComponents.ITEM_CHARGE.get());
        float value = stored == null ? 0f : Math.min(capacity, Math.max(0f, stored));
        return new ItemCharge(capacity, value);
    }

    static void writeCharge(ItemStack stack, ItemCharge charge) {
        stack.set(ModDataComponents.ITEM_CHARGE.get(), charge.stored());
    }
}
