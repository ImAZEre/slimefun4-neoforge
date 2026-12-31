package io.github.imazere.slimefun.bridge.gadget;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import io.github.imazere.slimefun.bridge.inventory.LogicalItemStackBridge;

/** Upstream magic eye: ender pearl only while full ender armor is worn. */
public final class MagicEyeEnderArmor {
    private MagicEyeEnderArmor() {}

    public static boolean tryLaunchPearl(Player player) {
        if (!wearsFullEnderSet(player)) {
            return false;
        }
        if (!(player.level() instanceof ServerLevel level)) {
            return false;
        }
        ThrownEnderpearl pearl = new ThrownEnderpearl(level, player, new ItemStack(Items.ENDER_PEARL));
        pearl.setPos(player.getX(), player.getEyeY() - 0.1, player.getZ());
        Vec3 look = player.getLookAngle();
        pearl.shoot(look.x, look.y, look.z, 1.5f, 1.0f);
        level.addFreshEntity(pearl);
        return true;
    }

    static boolean wearsFullEnderSet(Player player) {
        return pathEquals(player.getItemBySlot(EquipmentSlot.HEAD), "ender_helmet")
                && pathEquals(player.getItemBySlot(EquipmentSlot.CHEST), "ender_chestplate")
                && pathEquals(player.getItemBySlot(EquipmentSlot.LEGS), "ender_leggings")
                && pathEquals(player.getItemBySlot(EquipmentSlot.FEET), "ender_boots");
    }

    private static boolean pathEquals(ItemStack stack, String path) {
        return LogicalItemStackBridge.fromItemStack(stack)
                .slimefunId()
                .filter(id -> path.equals(id.path()))
                .isPresent();
    }
}