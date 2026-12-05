package io.github.imazere.slimefun.bridge.food;

import java.util.Optional;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.food.FoodComponent;
import io.github.imazere.slimefun.api.food.FoodEffect;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.bridge.inventory.LogicalItemStackBridge;

/**
 * Applies registered {@link FoodComponent} hunger / saturation / effects when a Slimefun food is
 * finished.
 */
@EventBusSubscriber(modid = Slimefun.MOD_ID)
public final class FoodGameEvents {
    private FoodGameEvents() {}

    @SubscribeEvent
    public static void onItemUseFinish(LivingEntityUseItemEvent.Finish event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide()) {
            return;
        }

        ItemStack stack = event.getItem();
        Optional<SlimefunItemId> id = LogicalItemStackBridge.fromItemStack(stack).slimefunId();
        if (id.isEmpty()) {
            return;
        }

        Optional<FoodComponent> food = Slimefun.api().foods().get(id.get());
        if (food.isEmpty()) {
            return;
        }

        FoodComponent component = food.get();
        if (entity instanceof Player player) {
            FoodData data = player.getFoodData();
            data.setFoodLevel(Mth.clamp(data.getFoodLevel() + component.nutrition(), 0, 20));
            data.setSaturation(
                    Mth.clamp(data.getSaturationLevel() + component.saturation(), 0.0F, data.getFoodLevel()));
        }

        for (FoodEffect effect : component.effects()) {
            if (entity.getRandom().nextFloat() > effect.chance()) {
                continue;
            }
            Optional<Holder.Reference<MobEffect>> holder =
                    BuiltInRegistries.MOB_EFFECT.get(Identifier.parse(effect.potionId()));
            holder.ifPresent(
                    h -> entity.addEffect(
                            new MobEffectInstance(h, effect.durationTicks(), effect.amplifier())));
        }
    }
}
