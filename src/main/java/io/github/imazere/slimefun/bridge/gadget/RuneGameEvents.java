package io.github.imazere.slimefun.bridge.gadget;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import net.minecraft.core.particles.ParticleTypes;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.item.SlimefunItem;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.bridge.inventory.LogicalItemStackBridge;
import io.github.imazere.slimefun.bridge.world.SlimefunLightning;
import io.github.imazere.slimefun.bridge.world.SlimefunProtectionManager;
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
                level, 20, () -> beginRuneRitual(level, player, tossed, enchant, soulbound));
    }

    private static void beginRuneRitual(
            ServerLevel level,
            Player player,
            ItemEntity tossedRune,
            boolean enchant,
            boolean soulbound) {
        if (!tossedRune.isAlive()) {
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
            } else {
                player.sendSystemMessage(Component.literal("§cThat item cannot be enchanted."));
            }
            return;
        }
        if (slimefunPath(item).filter(p -> p.startsWith("ancient_rune_")).isPresent()) {
            return;
        }
        if (soulbound && (targetEntity.hasPickUpDelay() || !canApplySoulbound(item))) {
            player.sendSystemMessage(Component.literal("§cThat item cannot be soulbound."));
            return;
        }
        ItemStack result = item.copy();
        if (enchant) {
            if (!enchantRandom(player, result)) {
                player.sendSystemMessage(Component.literal("§cThat item cannot be enchanted."));
                return;
            }
        } else {
            result.set(ModDataComponents.RUNE_SOULBOUND.get(), true);
        }
        Vec3 strike = tossedRune.position();
        SlimefunLightning.strikeEffect(level, strike);
        ItemStack runeBefore = tossedRune.getItem().copy();
        SlimefunServerTasks.runAfterTicks(
                level,
                10,
                () -> finishRuneRitual(level, player, tossedRune, targetEntity, runeBefore, result, enchant, soulbound, strike));
    }

    private static void finishRuneRitual(
            ServerLevel level,
            Player player,
            ItemEntity tossedRune,
            ItemEntity targetEntity,
            ItemStack runeBefore,
            ItemStack result,
            boolean enchant,
            boolean soulbound,
            Vec3 strike) {
        if (!tossedRune.isAlive()
                || !targetEntity.isAlive()
                || runeBefore.isEmpty()
                || runeBefore.getCount() != 1
                || targetEntity.getItem().getCount() != 1) {
            if (soulbound) {
                player.sendSystemMessage(Component.literal("§cThat item cannot be soulbound."));
            } else if (enchant) {
                player.sendSystemMessage(Component.literal("§cThat item cannot be enchanted."));
            }
            return;
        }
        level.sendParticles(
                ParticleTypes.ENCHANTED_HIT, strike.x, strike.y, strike.z, 1, 0, 0, 0, 0);
        if (enchant) {
            level.playSound(
                    null,
                    targetEntity.blockPosition(),
                    net.minecraft.sounds.SoundEvents.ENCHANTMENT_TABLE_USE,
                    net.minecraft.sounds.SoundSource.PLAYERS,
                    1f,
                    1f);
            player.sendSystemMessage(Component.literal("§aThe item has been enchanted."));
        } else {
            level.explode(
                    null,
                    level.damageSources().explosion(null, null),
                    null,
                    strike.x,
                    strike.y,
                    strike.z,
                    0f,
                    false,
                    Level.ExplosionInteraction.NONE);
            level.playSound(
                    null,
                    targetEntity.blockPosition(),
                    net.minecraft.sounds.SoundEvents.BEACON_ACTIVATE,
                    net.minecraft.sounds.SoundSource.PLAYERS,
                    1f,
                    1f);
            player.sendSystemMessage(Component.literal("§aThe item has been bound to your soul."));
        }
        targetEntity.discard();
        tossedRune.discard();
        ItemEntity dropped = new ItemEntity(level, strike.x, strike.y, strike.z, result);
        dropped.setDefaultPickUpDelay();
        level.addFreshEntity(dropped);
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
        if (!SlimefunProtectionManager.hasPermission(
                event.getEntity(), villager, SlimefunProtectionManager.Interaction.INTERACT_ENTITY)) {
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
            serverLevel.playSound(
                    null,
                    villager.blockPosition(),
                    net.minecraft.sounds.SoundEvents.VILLAGER_CELEBRATE,
                    net.minecraft.sounds.SoundSource.NEUTRAL,
                    1f,
                    1.4f);
            serverLevel.sendParticles(
                    ParticleTypes.CRIMSON_SPORE,
                    villager.getX(),
                    villager.getY() + 1,
                    villager.getZ(),
                    10,
                    0,
                    0.25,
                    0,
                    0);
            serverLevel.sendParticles(
                    ParticleTypes.ENCHANT,
                    villager.getX(),
                    villager.getY() + 1,
                    villager.getZ(),
                    5,
                    0.04,
                    1,
                    0.04,
                    0);
        }
        villager.setVillagerData(villager.getVillagerData().withLevel(1));
        villager.setVillagerXp(0);
        villager.getOffers().clear();
        if (!event.getEntity().isCreative()) {
            event.getItemStack().shrink(1);
        }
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
        Optional<SlimefunItemId> sfId = LogicalItemStackBridge.fromItemStack(item).slimefunId();
        if (sfId.isPresent()) {
            Optional<SlimefunItem> def = Slimefun.api().items().get(sfId.get());
            if (def.isPresent() && !def.get().isEnchantable()) {
                return false;
            }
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