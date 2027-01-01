package io.github.imazere.slimefun.mixin;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import io.github.imazere.slimefun.bridge.gadget.TalismanEnchantmentHooks;

@Mixin(EnchantmentMenu.class)
public abstract class EnchantmentMenuMixin {
    @Redirect(
            method = "lambda$clickMenuButton$0",
            at = @At(
                    value = "INVOKE",
                    target =
                            "Lnet/minecraft/world/item/Item;applyEnchantments(Lnet/minecraft/world/item/ItemStack;Ljava/util/List;)Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack slimefun$applyEnchantmentsWithTalismans(
            Item item,
            ItemStack stack,
            List<EnchantmentInstance> enchantments,
            ItemStack itemStack,
            int buttonId,
            Player player,
            int enchantmentCost,
            ItemStack currency,
            Level level,
            BlockPos pos) {
        TalismanEnchantmentHooks.mutateBeforeApply(player, stack, enchantments);
        return item.applyEnchantments(stack, enchantments);
    }
}