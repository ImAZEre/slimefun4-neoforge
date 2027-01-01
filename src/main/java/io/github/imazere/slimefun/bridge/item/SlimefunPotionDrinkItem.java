package io.github.imazere.slimefun.bridge.item;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PotionItem;

/** Potion drink that keeps a Slimefun catalog display name instead of water-potion naming. */
public final class SlimefunPotionDrinkItem extends PotionItem {
    private final Component displayName;

    public SlimefunPotionDrinkItem(Properties properties, Component displayName) {
        super(properties);
        this.displayName = displayName;
    }

    @Override
    public Component getName(ItemStack stack) {
        return displayName.copy();
    }
}