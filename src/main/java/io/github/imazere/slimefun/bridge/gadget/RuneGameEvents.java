package io.github.imazere.slimefun.bridge.gadget;

import java.util.ArrayList;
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
import net.minecraft.world.item.enchantment.Enchantment;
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
import io.github.imazere.slimefun.bridge.world.SlimefunServerTasks;
import io.github.imazere.slimefun.registry.ModDataComponents;

/**
 * Active ancient runes: enchant / soulbind nearby items and reset villagers.
 */
@EventBusSubscriber(modid = Slimefun.MOD_ID)
public final class RuneGameEvents {
    private static final double RANGE = 1.5;

    private RuneGameEvents() {}

    @SubscribeEvent
    public static void onToss(ItemTossEvent event) {
        if (!(event.getPlayer().level() instanceof ServerLevel level)) {
            return;
        }
        ItemEntity tossed = event.getEntity();
        ItemStack runeStack = tossed.getItem();
        Optional<String> path = slimefunPath(runeStack);
        if (path.isEmpty()) {
            return;
        }
        String runePath = path.get();
        boolean enchant = "ancient_rune_enchantment".equals(runePath);
        boolean soulbound = "ancient_rune_soulbound".equals(runePath);
        if (!enchant && !soulbound) {
            return;
        }
        Player player = event.getPlayer();
        SlimefunServerTasks.runAfterTicks(
                level,
                20,
                () -> activateDroppedRune(level, player, tossed, runeStack.copy(), enchant, soulbound));
    }

    private static void activateDroppedRune(
            ServerLevel level,
            Player player,
            ItemEntity tossedRune,
            ItemStack runeStack,
            boolean enchant,
            boolean soulbound) {
        if (!tossedRune.isAlive() || runeStack.isEmpty()) {
            return;
        }
        AABB box = tossedRune.getBoundingBox().inflate(RANGE);
        List<ItemEntity> nearby =
                level.getEntitiesOfClass(ItemEntity.class, box, e -> e != tossedRune && e.isAlive());
        if (nearby.isEmpty()) {
            return;
        }
        ItemEntity targetEntity = nearby.getFirst();
        ItemStack item = targetEntity.getItem();
        if (item.isEmpty() || item.getCount() != 1) {
            if (soulbound) {
                player.sendSystemMessage(Component.literal("§cThat item cannot be soulbound."));
            }
            return;
        }
        if (slimefunPath(item).filter(p -> p.startsWith("ancient_rune_")).isPresent()) {
            return;
        }
        if (enchant) {
            if (!enchantRandom(player, item)) {
                player.sendSystemMessage(Component.literal("§cThat item cannot be enchanted."));
                return;
            }
        } else if (canApplySoulbound(item)) {
            item.set(ModDataComponents.RUNE_SOULBOUND.get(), true);
        } else {
            player.sendSystemMessage(Component.literal("§cThat item cannot be soulbound."));
            return;
        }
        SlimefunServerTasks.runAfterTicks(level, 10, () -> {
            if (!targetEntity.isAlive() || !tossedRune.isAlive()) {
                return;
            }
            targetEntity.setItem(item);
            ItemStack rune = tossedRune.getItem();
            rune.shrink(1);
            if (rune.isEmpty()) {
                tossedRune.discard();
            } else {
                tossedRune.setItem(rune);
            }
            level.playSound(
                    null,
                    targetEntity.blockPosition(),
                    net.minecraft.sounds.SoundEvents.ENCHANTMENT_TABLE_USE,
                    net.minecraft.sounds.SoundSource.PLAYERS,
                    1f,
                    1f);
        });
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
        if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer serverPlayer
                && serverPlayer.gameMode.getGameModeForPlayer() == net.minecraft.world.level.GameType.ADVENTURE) {
            return;
        }
        String professionPath = villager.getVillagerData()
                .profession()
                .unwrapKey()
                .map(key -> key.identifier().getPath())
                .orElse("none");
        if ("none".equals(professionPath) || "nitwit".equals(professionPath)) {
            event.getEntity().sendSystemMessage(Component.literal("§cThis villager cannot be reset."));
            event.setCanceled(true);
            return;
        }
        if (villager.level() instanceof ServerLevel serverLevel) {
            serverLevel.registryAccess()
                    .lookupOrThrow(Registries.VILLAGER_PROFESSION)
                    .get(Identifier.parse("minecraft:none"))
                    .ifPresent(holder -> villager.setVillagerData(
                            villager.getVillagerData().withProfession(holder)));
        }
        villager.setVillagerData(villager.getVillagerData().withLevel(1));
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
        if ("ancient_rune_enchantment".equals(path)
                || "ancient_rune_soulbound".equals(path)
                || "ancient_rune_villagers".equals(path)) {
            player.sendSystemMessage(
                    Component.literal("§7Drop the rune on an item, or use villagers rune on a villager."));
            event.setCanceled(true);
        }
    }

    private static boolean enchantRandom(Player player, ItemStack item) {
        if (!(player.level() instanceof ServerLevel level)) {
            return false;
        }
        var lookup = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        List<net.minecraft.core.Holder<Enchantment>> applicable = new ArrayList<>();
        lookup.listElements().forEach(holder -> {
            if (holder.is(net.minecraft.tags.EnchantmentTags.CURSE)) {
                return;
            }
            if (holder.value().canEnchant(item)) {
                applicable.add(holder);
            }
        });
        removeConflictingEnchantments(item, applicable);
        if (applicable.isEmpty()) {
            return false;
        }
        var pick = applicable.get(player.getRandom().nextInt(applicable.size()));
        ItemEnchantments.Mutable mutable =
                new ItemEnchantments.Mutable(EnchantmentHelper.getEnchantmentsForCrafting(item));
        int enchantLevel = 1 + player.getRandom().nextInt(Math.max(1, pick.value().getMaxLevel()));
        mutable.set(pick, enchantLevel);
        EnchantmentHelper.setEnchantments(item, mutable.toImmutable());
        return true;
    }

    private static void removeConflictingEnchantments(
            ItemStack item, List<net.minecraft.core.Holder<Enchantment>> potentials) {
        ItemEnchantments existing = EnchantmentHelper.getEnchantmentsForCrafting(item);
        for (var entry : existing.entrySet()) {
            net.minecraft.core.Holder<Enchantment> onItem = entry.getKey();
            potentials.removeIf(candidate ->
                    candidate.value().equals(onItem.value())
                            || !Enchantment.areCompatible(onItem, candidate));
        }
    }

    private static boolean canApplySoulbound(ItemStack item) {
        if (item.has(ModDataComponents.RUNE_SOULBOUND.get())) {
            return false;
        }
        Optional<SlimefunItemId> id = LogicalItemStackBridge.fromItemStack(item).slimefunId();
        if (id.isPresent() && id.get().path().startsWith("soulbound_")) {
            return false;
        }
        return true;
    }

    private static Optional<String> slimefunPath(ItemStack stack) {
        return LogicalItemStackBridge.fromItemStack(stack).slimefunId().map(SlimefunItemId::path);
    }
}