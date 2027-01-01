package io.github.imazere.slimefun.bridge.food;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.Prediction;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.food.FoodComponent;
import io.github.imazere.slimefun.api.food.FoodEffect;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.bridge.gadget.RadiationGameEvents;
import io.github.imazere.slimefun.bridge.inventory.LogicalItemStackBridge;

/**
 * Applies registered {@link FoodComponent} effects when a Slimefun food is finished, plus upstream
 * jerky / fortune / diet / medicine / juice bonuses (vanilla {@code bindFood} already applies nutrition).
 */
@EventBusSubscriber(modid = Slimefun.MOD_ID)
public final class FoodGameEvents {
    private static final Set<String> JUICE_POTIONS = Set.of(
            "apple_juice",
            "carrot_juice",
            "melon_juice",
            "pumpkin_juice",
            "sweet_berry_juice",
            "glow_berry_juice",
            "golden_apple_juice",
            "christmas_milk",
            "christmas_chocolate_milk",
            "christmas_egg_nog",
            "christmas_apple_cider",
            "christmas_hot_chocolate");

    private static final Set<String> MEAT_JERKY = Set.of(
            "beef_jerky",
            "pork_jerky",
            "chicken_jerky",
            "mutton_jerky",
            "rabbit_jerky",
            "fish_jerky");

    /** Upstream English {@code messages.fortune-cookie} lines (gray {@code &7} prefix). */
    private static final List<String> FORTUNES = List.of(
            "§7Help me, I am trapped in a Fortune Cookie Factory!",
            "§7You will die tomorrow...     by a Creeper",
            "§7At some point in your Life something bad will happen!!!",
            "§7Next week you will notice that this is not the real world, you are in a computer game",
            "§7This cookie will taste good in a few seconds",
            "§7The last word you will hear is gonna be \"EXTERMINATE!!!\"",
            "§7Whatever you do, do not hug a Creeper... I tried it. It feels good, but it's not worth it.",
            "§742. The answer is 42.",
            "§7A Walshy a day will keep the troubles away.",
            "§7Never dig straight down!",
            "§7Tis but a flesh wound!",
            "§7Always look on the bright side of life!",
            "§7This one was actually a Biscuit and not a Cookie",
            "§7Neon signs are LIT!");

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

        String path = id.get().path();

        if (JUICE_POTIONS.contains(path)) {
            finishJuice(entity, path);
            return;
        }

        if ("medicine".equals(path) && entity instanceof Player player) {
            applyMedicine(player);
            returnBottle(entity);
            return;
        }

        Optional<FoodComponent> food = Slimefun.api().foods().get(id.get());
        if (food.isEmpty()) {
            return;
        }

        FoodComponent component = food.get();
        for (FoodEffect effect : component.effects()) {
            if (entity.getRandom().nextFloat() > effect.chance()) {
                continue;
            }
            applyEffect(entity, effect.potionId(), effect.durationTicks(), effect.amplifier());
        }

        if (!(entity instanceof Player player)) {
            return;
        }

        if (MEAT_JERKY.contains(path)) {
            addSaturationBonus(player, 6.0f);
        } else if ("fortune_cookie".equals(path)) {
            String fortune = FORTUNES.get(ThreadLocalRandom.current().nextInt(FORTUNES.size()));
            player.sendSystemMessage(Component.literal(fortune));
        } else if ("monster_jerky".equals(path)) {
            entity.removeEffect(MobEffects.HUNGER);
            applyEffect(entity, "minecraft:saturation", 5, 0);
        } else if ("diet_cookie".equals(path)) {
            entity.removeEffect(MobEffects.LEVITATION);
            applyEffect(entity, "minecraft:levitation", 60, 1);
        }
    }

    private static void applyMedicine(Player player) {
        player.heal(8.0f);
        player.clearFire();
        player.removeEffect(MobEffects.POISON);
        player.removeEffect(MobEffects.WITHER);
        player.removeEffect(MobEffects.SLOWNESS);
        player.removeEffect(MobEffects.MINING_FATIGUE);
        player.removeEffect(MobEffects.WEAKNESS);
        player.removeEffect(MobEffects.NAUSEA);
        player.removeEffect(MobEffects.BLINDNESS);
        player.removeEffect(MobEffects.BAD_OMEN);
        RadiationGameEvents.clearExposure(player);
    }

    private static void addSaturationBonus(Player player, float bonus) {
        var data = player.getFoodData();
        data.setSaturation(Mth.clamp(data.getSaturationLevel() + bonus, 0.0F, data.getFoodLevel()));
    }

    /** Upstream {@code Juice} saturation/absorption potions (amp 0) plus glass bottle return. */
    public static void finishJuice(LivingEntity entity, String path) {
        applyJuiceEffects(entity, path);
        returnBottle(entity);
    }

    public static void applyJuiceEffects(LivingEntity entity, String path) {
        if ("golden_apple_juice".equals(path)) {
            applyEffect(entity, "minecraft:absorption", 400, 0);
        } else {
            applyEffect(entity, "minecraft:saturation", juiceSaturationDuration(path), 0);
        }
    }

    private static int juiceSaturationDuration(String path) {
        return switch (path) {
            case "christmas_milk" -> 4;
            case "christmas_egg_nog" -> 6;
            case "christmas_chocolate_milk" -> 11;
            case "christmas_apple_cider", "christmas_hot_chocolate" -> 13;
            default -> 5;
        };
    }

    private static void returnBottle(LivingEntity entity) {
        if (!(entity instanceof Player player)) {
            return;
        }
        ItemStack bottle = new ItemStack(Items.GLASS_BOTTLE);
        if (!player.getInventory().add(bottle)) {
            player.drop(bottle, false, Prediction.PREDICTED);
        }
    }

    private static void applyEffect(LivingEntity entity, String effectId, int duration, int amplifier) {
        Optional<Holder.Reference<MobEffect>> holder =
                BuiltInRegistries.MOB_EFFECT.get(Identifier.parse(effectId));
        holder.ifPresent(h -> entity.addEffect(new MobEffectInstance(h, duration, amplifier)));
    }
}