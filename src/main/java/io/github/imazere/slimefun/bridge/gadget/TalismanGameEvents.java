package io.github.imazere.slimefun.bridge.gadget;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.entity.player.PlayerDestroyItemEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEnchantItemEvent;
import net.neoforged.neoforge.event.entity.player.PlayerXpEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.catalog.gameplay.MagicianEnchantLogic;
import io.github.imazere.slimefun.api.catalog.gameplay.TalismanProc;
import io.github.imazere.slimefun.api.catalog.gameplay.TalismanSpec;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.bridge.combat.CombatGameEvents;
import io.github.imazere.slimefun.bridge.world.SlimefunServerTasks;

/**
 * Non-combat talisman procs: block break, sprint, XP, enchant (magician/wizard), entity kill.
 */
@EventBusSubscriber(modid = Slimefun.MOD_ID)
public final class TalismanGameEvents {
    private static final Map<UUID, Boolean> WAS_SPRINTING = new WeakHashMap<>();

    private TalismanGameEvents() {}

    @SubscribeEvent
    public static void onBreakBlock(BreakBlockEvent event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        Player player = event.getPlayer();
        BlockState state = event.getState();
        TalismanSpec.Trigger trigger = TalismanSpec.Trigger.BLOCK_BREAK;
        if (state.is(BlockTags.CROPS) || isFarmCrop(state)) {
            trigger = TalismanSpec.Trigger.CROP_HARVEST;
        }
        List<SlimefunItemId> carried = CombatGameEvents.collectTalismanIds(player);
        if (trigger == TalismanSpec.Trigger.BLOCK_BREAK) {
            if (tryProcId(player, "miner_talisman", trigger)) {
                duplicateBlockDrops(event, player);
            } else {
                tryProc(player, trigger);
            }
        } else if (tryProcId(player, "farmer_talisman", trigger)) {
            duplicateBlockDrops(event, player);
        } else {
            tryProc(player, trigger);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) {
            return;
        }
        boolean sprinting = player.isSprinting();
        boolean was = WAS_SPRINTING.getOrDefault(player.getUUID(), false);
        WAS_SPRINTING.put(player.getUUID(), sprinting);
        if (sprinting && !was) {
            tryProc(player, TalismanSpec.Trigger.SPRINT);
        }
    }

    @SubscribeEvent
    public static void onExperienceDrop(LivingExperienceDropEvent event) {
        Player attacker = event.getAttackingPlayer();
        if (attacker == null || attacker.level().isClientSide()) {
            return;
        }
        tryProc(attacker, TalismanSpec.Trigger.EXP_GAIN);
    }

    @SubscribeEvent
    public static void onXpChange(PlayerXpEvent.XpChange event) {
        Player player = event.getEntity();
        if (player.level().isClientSide() || event.getAmount() <= 0) {
            return;
        }
        if (tryProcId(player, "wise_talisman", TalismanSpec.Trigger.EXP_GAIN)) {
            event.setAmount(event.getAmount() * 2);
        }
    }

    @SubscribeEvent
    public static void onItemBreak(PlayerDestroyItemEvent event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) {
            return;
        }
        ItemStack broken = event.getOriginal();
        if (broken.isEmpty() || broken.getMaxDamage() <= 0) {
            return;
        }
        if (!tryProcId(player, "anvil_talisman", TalismanSpec.Trigger.BLOCK_BREAK)) {
            return;
        }
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        ItemStack repaired = broken.copy();
        repaired.setDamageValue(0);
        net.minecraft.world.InteractionHand hand = event.getHand();
        SlimefunServerTasks.runAfterTicks(level, 1, () -> {
            if (hand != null) {
                player.setItemInHand(hand, repaired);
            } else if (!player.getInventory().add(repaired)) {
                player.drop(repaired, false, net.minecraft.util.Prediction.PREDICTED);
            }
        });
    }

    @SubscribeEvent
    public static void onEnchant(PlayerEnchantItemEvent event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) {
            return;
        }
        ItemStack enchanted = event.getEnchantedItem();
        List<SlimefunItemId> carried = CombatGameEvents.collectTalismanIds(player);

        Optional<TalismanProc.Activation> magician =
                TalismanProc.tryActivate(TalismanSpec.Trigger.ENCHANT, carried);
        if (magician.isPresent()
                && "magician_talisman".equals(magician.get().talismanId().path())) {
            applyMagicianExtra(player, enchanted);
            if (magician.get().consumable()) {
                CombatGameEvents.consumeTalisman(player, magician.get().talismanId());
            }
        } else if (magician.isPresent()) {
            CombatGameEvents.applyEffects(player, magician.get().effects());
            if (magician.get().consumable()) {
                CombatGameEvents.consumeTalisman(player, magician.get().talismanId());
            }
        }

        // Wizard is a separate talisman id; try specifically if carried.
        if (carried.stream().anyMatch(id -> "wizard_talisman".equals(id.path()))) {
            Optional<TalismanProc.Activation> wizard = TalismanProc.tryActivate(
                    TalismanSpec.Trigger.ENCHANT,
                    carried.stream().filter(id -> "wizard_talisman".equals(id.path())).toList());
            if (wizard.isPresent()) {
                applyWizardBoost(player, enchanted);
                if (wizard.get().consumable()) {
                    CombatGameEvents.consumeTalisman(player, wizard.get().talismanId());
                }
            }
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (dead.level().isClientSide()) {
            return;
        }
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) {
            return;
        }
        tryProc(player, TalismanSpec.Trigger.ENTITY_KILL);
    }

    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        if (event.getEntity().level().isClientSide()) {
            return;
        }
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!tryProcId(player, "hunter_talisman", TalismanSpec.Trigger.ENTITY_KILL)) {
            return;
        }
        List<net.minecraft.world.entity.item.ItemEntity> extra = new ArrayList<>();
        for (var drop : event.getDrops()) {
            extra.add(new net.minecraft.world.entity.item.ItemEntity(
                    drop.level(), drop.getX(), drop.getY(), drop.getZ(), drop.getItem().copy()));
        }
        event.getDrops().addAll(extra);
    }

    private static void applyMagicianExtra(Player player, ItemStack enchanted) {
        Set<String> existing = new HashSet<>();
        ItemEnchantments enchants = EnchantmentHelper.getEnchantmentsForCrafting(enchanted);
        enchants
                .keySet()
                .forEach(holder -> existing.add(holder.unwrapKey()
                        .map(ResourceKey::identifier)
                        .map(Object::toString)
                        .orElse("")));
        List<MagicianEnchantLogic.EnchantPick> candidates = new ArrayList<>();
        var lookup = player.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        lookup.listElements().forEach(ref -> {
            String id = ref.key().identifier().toString();
            int max = Math.max(1, ref.value().getMaxLevel());
            for (int level = 1; level <= max; level++) {
                candidates.add(new MagicianEnchantLogic.EnchantPick(id, level));
            }
        });
        Optional<MagicianEnchantLogic.EnchantPick> pick = MagicianEnchantLogic.pickExtra(
                existing,
                candidates,
                candidate -> {
                    Optional<Holder.Reference<Enchantment>> holder = lookup.get(
                            ResourceKey.create(
                                    Registries.ENCHANTMENT, Identifier.parse(candidate.enchantId())));
                    if (holder.isEmpty()) {
                        return false;
                    }
                    if (enchanted.is(Items.BOOK)) {
                        return false;
                    }
                    if (enchanted.is(Items.ENCHANTED_BOOK)) {
                        return true;
                    }
                    return holder.get().value().canEnchant(enchanted);
                });
        pick.ifPresent(extra -> {
            Optional<Holder.Reference<Enchantment>> holder = lookup.get(
                    ResourceKey.create(Registries.ENCHANTMENT, Identifier.parse(extra.enchantId())));
            holder.ifPresent(h -> enchanted.enchant(h, extra.level()));
        });
    }

    private static void applyWizardBoost(Player player, ItemStack enchanted) {
        ItemEnchantments enchants = EnchantmentHelper.getEnchantmentsForCrafting(enchanted);
        java.util.Map<String, Integer> map = new java.util.LinkedHashMap<>();
        enchants.entrySet().forEach(entry -> {
            String id = entry.getKey()
                    .unwrapKey()
                    .map(ResourceKey::identifier)
                    .map(Object::toString)
                    .orElse("");
            if (!id.isEmpty()) {
                map.put(id, entry.getIntValue());
            }
        });
        boolean allowFortune = true;
        java.util.Map<String, Integer> boosted = MagicianEnchantLogic.applyWizardBoost(map, allowFortune);
        var lookup = player.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        for (var entry : boosted.entrySet()) {
            lookup.get(ResourceKey.create(Registries.ENCHANTMENT, Identifier.parse(entry.getKey())))
                    .ifPresent(h -> mutable.set(h, entry.getValue()));
        }
        EnchantmentHelper.setEnchantments(enchanted, mutable.toImmutable());
    }

    private static void tryProc(Player player, TalismanSpec.Trigger trigger) {
        Optional<TalismanProc.Activation> activation = TalismanProc.tryActivate(
                trigger, CombatGameEvents.collectTalismanIds(player), player);
        if (activation.isEmpty()) {
            return;
        }
        CombatGameEvents.applyEffects(player, activation.get().effects());
        if (activation.get().consumable()) {
            CombatGameEvents.consumeTalisman(player, activation.get().talismanId());
        }
    }

    private static boolean tryProcId(Player player, String path, TalismanSpec.Trigger trigger) {
        List<SlimefunItemId> carried = CombatGameEvents.collectTalismanIds(player);
        List<SlimefunItemId> single = carried.stream()
                .filter(id -> path.equals(id.path()))
                .toList();
        if (single.isEmpty()) {
            return false;
        }
        Optional<TalismanProc.Activation> activation = TalismanProc.tryActivate(trigger, single, player);
        if (activation.isEmpty()) {
            return false;
        }
        CombatGameEvents.applyEffects(player, activation.get().effects());
        if (activation.get().consumable()) {
            CombatGameEvents.consumeTalisman(player, activation.get().talismanId());
        }
        return true;
    }

    private static void duplicateBlockDrops(BreakBlockEvent event, Player player) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        BlockState state = event.getState();
        BlockPos pos = event.getPos();
        ItemStack tool = player.getMainHandItem();
        for (ItemStack drop :
                Block.getDrops(state, level, pos, null, player, tool)) {
            Block.popResource(level, pos, drop.copy());
        }
    }

    private static boolean isFarmCrop(BlockState state) {
        String path = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        return path.contains("wheat")
                || path.contains("carrot")
                || path.contains("potato")
                || path.contains("beetroot")
                || path.contains("nether_wart")
                || path.contains("cocoa");
    }
}
