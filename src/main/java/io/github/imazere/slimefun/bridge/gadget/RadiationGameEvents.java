package io.github.imazere.slimefun.bridge.gadget;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.bridge.inventory.LogicalItemStackBridge;

/**
 * Radioactive materials increase exposure by stack size times material rate; symptoms follow
 * upstream {@code RadiationTask} thresholds.
 */
@EventBusSubscriber(modid = Slimefun.MOD_ID)
public final class RadiationGameEvents {
    private static final Map<UUID, Integer> EXPOSURE = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> GRACE_UNTIL_TICK = new ConcurrentHashMap<>();
    private static final int GRACE_TICKS = 300;
    private static final Set<String> HAZMAT = Set.of(
            "scuba_helmet", "hazmat_chestplate", "hazmat_leggings", "rubber_boots");

    private RadiationGameEvents() {}

    public static void clearExposure(Player player) {
        if (player != null) {
            EXPOSURE.remove(player.getUUID());
        }
    }

    @SubscribeEvent
    public static void onPlayerDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof Player player) {
            GRACE_UNTIL_TICK.put(player.getUUID(), player.level().getGameTime() + GRACE_TICKS);
            EXPOSURE.remove(player.getUUID());
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()
                || player.isCreative()
                || player.isSpectator()
                || player.tickCount % 20 != 0) {
            return;
        }
        long now = player.level().getGameTime();
        Long grace = GRACE_UNTIL_TICK.get(player.getUUID());
        if (grace != null && now < grace) {
            return;
        }
        if (wearingFullHazmat(player)) {
            int current = EXPOSURE.getOrDefault(player.getUUID(), 0);
            if (current > 0) {
                EXPOSURE.put(player.getUUID(), current - 1);
            } else {
                EXPOSURE.remove(player.getUUID());
            }
            return;
        }
        int gain = exposureGain(player);
        if (gain <= 0) {
            int current = EXPOSURE.getOrDefault(player.getUUID(), 0);
            if (current > 0) {
                int remaining = current - 1;
                if (remaining > 0) {
                    EXPOSURE.put(player.getUUID(), remaining);
                    applySymptoms(player, remaining);
                } else {
                    EXPOSURE.remove(player.getUUID());
                }
            } else {
                EXPOSURE.remove(player.getUUID());
            }
            return;
        }
        int level = EXPOSURE.merge(player.getUUID(), gain, Integer::sum);
        applySymptoms(player, level);
    }

    private static void applySymptoms(Player player, int level) {
        if (level >= 100) {
            player.addEffect(new MobEffectInstance(MobEffects.INSTANT_DAMAGE, 1, 49, true, true));
        }
        if (level >= 75) {
            player.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 0, true, true));
            player.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 3, true, true));
        } else if (level >= 25) {
            player.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 0, true, true));
        }
        if (level >= 50) {
            player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 4, true, true));
        }
        if (level >= 10) {
            player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 100, 3, true, true));
        }
    }

    private static int exposureGain(Player player) {
        int sum = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            int rate = exposureRatePerItem(stack);
            if (rate > 0) {
                sum += rate * stack.getCount();
            }
        }
        return sum;
    }

    private static int exposureRatePerItem(ItemStack stack) {
        Optional<SlimefunItemId> id = LogicalItemStackBridge.fromItemStack(stack).slimefunId();
        if (id.isEmpty()) {
            return 0;
        }
        return switch (id.get().path()) {
            case "tiny_uranium" -> 1;
            case "small_uranium" -> 2;
            case "uranium" -> 3;
            case "blistering_ingot" -> 3;
            case "blistering_ingot_2" -> 5;
            case "blistering_ingot_3" -> 5;
            case "boosted_uranium" -> 5;
            case "neptunium" -> 3;
            case "plutonium" -> 5;
            case "nether_ice" -> 2;
            case "enriched_nether_ice" -> 5;
            default -> 0;
        };
    }

    private static boolean wearingFullHazmat(Player player) {
        return isHazmat(player.getItemBySlot(EquipmentSlot.HEAD))
                && isHazmat(player.getItemBySlot(EquipmentSlot.CHEST))
                && isHazmat(player.getItemBySlot(EquipmentSlot.LEGS))
                && isHazmat(player.getItemBySlot(EquipmentSlot.FEET));
    }

    private static boolean isHazmat(ItemStack stack) {
        Optional<SlimefunItemId> id = LogicalItemStackBridge.fromItemStack(stack).slimefunId();
        return id.filter(sf -> HAZMAT.contains(sf.path())).isPresent();
    }
}