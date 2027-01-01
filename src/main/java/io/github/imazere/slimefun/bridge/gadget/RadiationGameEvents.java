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
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.bridge.inventory.LogicalItemStackBridge;

/**
 * Radioactive materials hurt players lacking a full hazmat set; exposure scales with material
 * radioactivity like upstream {@code RadioactiveItem}.
 */
@EventBusSubscriber(modid = Slimefun.MOD_ID)
public final class RadiationGameEvents {
    private static final Map<UUID, Integer> EXPOSURE = new ConcurrentHashMap<>();

    private static final Set<String> RADIOACTIVE = Set.of(
            "uranium",
            "neptunium",
            "plutonium",
            "boosted_uranium",
            "enriched_nether_ice",
            "nether_ice",
            "blistering_ingot",
            "blistering_ingot_2",
            "blistering_ingot_3",
            "tiny_uranium",
            "small_uranium");
    private static final Set<String> HAZMAT = Set.of(
            "scuba_helmet",
            "hazmat_chestplate",
            "hazmat_leggings",
            "rubber_boots");

    private RadiationGameEvents() {}

    public static void clearExposure(Player player) {
        if (player != null) {
            EXPOSURE.remove(player.getUUID());
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide() || player.tickCount % 40 != 0) {
            return;
        }
        if (wearingFullHazmat(player)) {
            EXPOSURE.remove(player.getUUID());
            return;
        }
        int rate = maxExposureRate(player);
        if (rate <= 0) {
            EXPOSURE.remove(player.getUUID());
            return;
        }
        int level = EXPOSURE.merge(player.getUUID(), rate, Integer::sum);
        int witherAmp = Math.min(3, level / 8);
        int poisonAmp = Math.min(2, level / 12);
        player.addEffect(new MobEffectInstance(MobEffects.WITHER, 60, witherAmp, true, true));
        player.addEffect(new MobEffectInstance(MobEffects.POISON, 60, poisonAmp, true, true));
        if (level > 24) {
            player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 0, true, true));
        }
    }

    private static int maxExposureRate(Player player) {
        int max = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            max = Math.max(max, exposureRate(stack));
        }
        return max;
    }

    private static int exposureRate(ItemStack stack) {
        Optional<SlimefunItemId> id = LogicalItemStackBridge.fromItemStack(stack).slimefunId();
        if (id.isEmpty()) {
            return 0;
        }
        return switch (id.get().path()) {
            case "tiny_uranium" -> 1;
            case "small_uranium" -> 3;
            case "uranium" -> 6;
            case "blistering_ingot" -> 4;
            case "blistering_ingot_2" -> 6;
            case "blistering_ingot_3" -> 8;
            case "boosted_uranium" -> 7;
            case "neptunium", "plutonium" -> 10;
            case "enriched_nether_ice", "nether_ice" -> 2;
            default -> RADIOACTIVE.contains(id.get().path()) ? 2 : 0;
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