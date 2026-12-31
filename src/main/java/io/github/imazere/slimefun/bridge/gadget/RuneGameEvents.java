package io.github.imazere.slimefun.bridge.gadget;

import java.util.List;
import java.util.Optional;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.bridge.inventory.LogicalItemStackBridge;
import io.github.imazere.slimefun.registry.ModDataComponents;

/**
 * Active ancient runes: enchant / soulbind nearby items, reset villagers, and elemental buffs on use.
 */
@EventBusSubscriber(modid = Slimefun.MOD_ID)
public final class RuneGameEvents {
    private RuneGameEvents() {}

    @SubscribeEvent
    public static void onToss(ItemTossEvent event) {
        if (event.getPlayer().level().isClientSide()) {
            return;
        }
        ItemEntity tossed = event.getEntity();
        ItemStack runeStack = tossed.getItem();
        Optional<String> path = slimefunPath(runeStack);
        if (path.isEmpty() || !path.get().startsWith("ancient_rune_")) {
            return;
        }
        String runePath = path.get();
        if (!"ancient_rune_enchantment".equals(runePath) && !"ancient_rune_soulbound".equals(runePath)) {
            return;
        }
        Player player = event.getPlayer();
        AABB box = tossed.getBoundingBox().inflate(1.5);
        List<ItemEntity> nearby =
                player.level().getEntitiesOfClass(ItemEntity.class, box, e -> e != tossed && e.isAlive());
        if (nearby.isEmpty()) {
            return;
        }
        ItemEntity target = nearby.getFirst();
        ItemStack item = target.getItem();
        if (item.isEmpty()) {
            return;
        }
        if ("ancient_rune_enchantment".equals(runePath)) {
            enchantRandom(player, item);
        } else {
            item.set(ModDataComponents.RUNE_SOULBOUND.get(), true);
        }
        runeStack.shrink(1);
        tossed.discard();
    }

    @SubscribeEvent
    public static void onVillagerInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide() || !(event.getTarget() instanceof Villager villager)) {
            return;
        }
        Optional<String> path = slimefunPath(event.getItemStack());
        if (path.filter("ancient_rune_villagers"::equals).isEmpty()) {
            return;
        }
        if (villager.level() instanceof ServerLevel serverLevel) {
            serverLevel.registryAccess()
                    .lookupOrThrow(Registries.VILLAGER_PROFESSION)
                    .get(Identifier.parse("minecraft:none"))
                    .ifPresent(holder -> villager.setVillagerData(
                            villager.getVillagerData().withProfession(holder)));
        }
        villager.setVillagerXp(0);
        villager.getOffers().clear();
        event.getItemStack().shrink(1);
        event.getEntity().sendSystemMessage(Component.literal("§aVillager profession reset."));
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onUse(PlayerInteractEvent.RightClickItem event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) {
            return;
        }
        String path = slimefunPath(event.getItemStack()).orElse("");
        if (path.startsWith("ancient_rune_")) {
            if ("ancient_rune_enchantment".equals(path)
                    || "ancient_rune_soulbound".equals(path)
                    || "ancient_rune_villagers".equals(path)) {
                player.sendSystemMessage(
                        Component.literal("§7Drop the rune on an item, or use villagers rune on a villager."));
                event.setCanceled(true);
                return;
            }
            applyElementalBuff(player, path);
            event.getItemStack().shrink(1);
            event.setCanceled(true);
        } else if ("blank_rune".equals(path)) {
            event.setCanceled(true);
        }
    }

    private static void enchantRandom(Player player, ItemStack item) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        var lookup = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        var options = lookup.listElements().toList();
        if (options.isEmpty()) {
            return;
        }
        var pick = options.get(player.getRandom().nextInt(options.size()));
        ItemEnchantments.Mutable mutable =
                new ItemEnchantments.Mutable(EnchantmentHelper.getEnchantmentsForCrafting(item));
        int enchantLevel = 1 + player.getRandom().nextInt(Math.max(1, pick.value().getMaxLevel()));
        mutable.set(pick, enchantLevel);
        EnchantmentHelper.setEnchantments(item, mutable.toImmutable());
    }

    private static void applyElementalBuff(Player player, String path) {
        if (path.contains("fire")) {
            player.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                    net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, 200, 0, true, false));
        } else if (path.contains("water")) {
            player.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                    net.minecraft.world.effect.MobEffects.WATER_BREATHING, 200, 0, true, false));
        } else if (path.contains("air")) {
            player.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                    net.minecraft.world.effect.MobEffects.SLOW_FALLING, 160, 0, true, false));
        }
    }

    private static Optional<String> slimefunPath(ItemStack stack) {
        return LogicalItemStackBridge.fromItemStack(stack).slimefunId().map(SlimefunItemId::path);
    }
}