package io.github.imazere.slimefun.bridge.gadget;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.ThreadLocalRandom;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.animal.equine.AbstractChestedHorse;
import net.minecraft.world.entity.monster.Ravager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerDestroyItemEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerXpEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.catalog.gameplay.TalismanBlockTags;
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
        BlockState state = event.getState();
        if (state.is(TalismanBlockTags.CAVEMAN_TRIGGERS)) {
            tryProcId(event.getPlayer(), "caveman_talisman", TalismanSpec.Trigger.BLOCK_BREAK);
        }
    }

    @SubscribeEvent
    public static void onBlockDrops(BlockDropsEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (!(event.getBreaker() instanceof Player player)) {
            return;
        }
        ItemStack tool = event.getTool();
        if (tool.isEmpty()) {
            return;
        }
        var enchantments = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        if (EnchantmentHelper.getItemEnchantmentLevel(
                        enchantments.getOrThrow(Enchantments.SILK_TOUCH), tool)
                > 0) {
            return;
        }
        BlockState state = event.getState();
        int fortune = EnchantmentHelper.getItemEnchantmentLevel(
                enchantments.getOrThrow(Enchantments.FORTUNE), tool);
        if (state.is(TalismanBlockTags.MINER_TRIGGERS)) {
            doubleMinerFarmerDrops(
                    event, player, level, state, fortune, "miner_talisman", TalismanSpec.Trigger.BLOCK_BREAK);
        }
        if (state.is(TalismanBlockTags.FARMER_TRIGGERS)) {
            doubleMinerFarmerDrops(
                    event, player, level, state, fortune, "farmer_talisman", TalismanSpec.Trigger.CROP_HARVEST);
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
        if (!tryProcId(player, "anvil_talisman", TalismanSpec.Trigger.ITEM_BREAK)) {
            return;
        }
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        ItemStack repaired = broken.copy();
        repaired.setDamageValue(0);
        net.minecraft.world.InteractionHand hand = event.getHand();
        int restoreSlot = resolveBrokenInventorySlot(player, broken, hand);
        SlimefunServerTasks.runAfterTicks(level, 1, () -> restoreRepairedItem(player, repaired, restoreSlot, hand));
    }

    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        if (event.getEntity().level().isClientSide()) {
            return;
        }
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) {
            return;
        }
        LivingEntity entity = event.getEntity();
        if (entity instanceof Player || entity instanceof ArmorStand) {
            return;
        }
        if (entity.canPickUpLoot() || event.getDrops().isEmpty()) {
            return;
        }
        if (!tryProcId(player, "hunter_talisman", TalismanSpec.Trigger.ENTITY_KILL)) {
            return;
        }
        List<ItemStack> filtered = new ArrayList<>();
        for (ItemEntity drop : event.getDrops()) {
            filtered.add(drop.getItem().copy());
        }
        if (entity instanceof AbstractChestedHorse horse && horse.hasChest()) {
            filtered.removeIf(stack -> stack.is(Items.CHEST));
            for (int i = 0; i < horse.getInventory().getContainerSize(); i++) {
                ItemStack stored = horse.getInventory().getItem(i);
                if (!stored.isEmpty()) {
                    filtered.removeIf(stack -> ItemStack.isSameItemSameComponents(stack, stored));
                }
            }
        }
        if (!(entity instanceof Ravager)) {
            filtered.removeIf(stack -> stack.is(Items.SADDLE));
        }
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack worn = entity.getItemBySlot(slot);
            if (!worn.isEmpty()) {
                filtered.removeIf(stack -> ItemStack.isSameItemSameComponents(stack, worn));
            }
        }
        for (ItemStack stack : filtered) {
            if (stack.isEmpty()) {
                continue;
            }
            ItemEntity clone = new ItemEntity(
                    entity.level(), entity.getX(), entity.getY(), entity.getZ(), stack.copy());
            event.getDrops().add(clone);
        }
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

    private static void doubleMinerFarmerDrops(
            BlockDropsEvent event,
            Player player,
            ServerLevel level,
            BlockState state,
            int fortuneLevel,
            String talismanPath,
            TalismanSpec.Trigger trigger) {
        if (!tryProcId(player, talismanPath, trigger)) {
            return;
        }
        int fortuneAmount = fortuneDropCount(state.getBlock(), fortuneLevel);
        boolean doubled = false;
        for (ItemEntity dropEntity : List.copyOf(event.getDrops())) {
            ItemStack dropped = dropEntity.getItem();
            if (dropped.getItem() instanceof BlockItem) {
                continue;
            }
            int amount = Math.max(1, (fortuneAmount * 2) - dropped.getCount());
            if (amount > 0) {
                Block.popResource(level, event.getPos(), dropped.copyWithCount(amount));
                doubled = true;
            }
        }
    }

    private static int fortuneDropCount(Block block, int fortuneLevel) {
        if (fortuneLevel <= 0) {
            return 1;
        }
        ThreadLocalRandom random = ThreadLocalRandom.current();
        int amount = random.nextInt(fortuneLevel + 2) - 1;
        amount = Math.max(amount, 1);
        if (block == net.minecraft.world.level.block.Blocks.LAPIS_ORE) {
            return (4 + random.nextInt(5)) * (amount + 1);
        }
        return amount + 1;
    }

    private static int resolveBrokenInventorySlot(
            Player player, ItemStack broken, net.minecraft.world.InteractionHand hand) {
        var inv = player.getInventory();
        if (ItemStack.isSameItemSameComponents(broken, inv.getSelectedItem())) {
            return inv.getSelectedSlot();
        }
        if (ItemStack.isSameItemSameComponents(broken, inv.getItem(40))) {
            return 40;
        }
        for (int slot : new int[] {39, 38, 37, 36}) {
            if (ItemStack.isSameItemSameComponents(broken, inv.getItem(slot))) {
                return slot;
            }
        }
        return -1;
    }

    private static int armorInventoryIndex(EquipmentSlot slot) {
        return switch (slot) {
            case FEET -> 36;
            case LEGS -> 37;
            case CHEST -> 38;
            case HEAD -> 39;
            default -> -1;
        };
    }

    private static void restoreRepairedItem(
            Player player, ItemStack repaired, int restoreSlot, net.minecraft.world.InteractionHand hand) {
        if (restoreSlot < 0) {
            return;
        }
        player.getInventory().setItem(restoreSlot, repaired);
    }
}
