package io.github.imazere.slimefun.bridge.gadget;

import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.catalog.gameplay.JetBootsSpec;
import io.github.imazere.slimefun.api.catalog.gameplay.JetpackSpec;
import io.github.imazere.slimefun.api.item.ItemCharge;
import io.github.imazere.slimefun.api.item.ItemCharge;
import io.github.imazere.slimefun.api.item.RechargeableItems;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.bridge.inventory.LogicalItemStackBridge;
import net.neoforged.neoforge.event.level.BlockEvent;

/** Worn armor and boot effects from upstream Slimefun 4 listeners. */
@EventBusSubscriber(modid = Slimefun.MOD_ID)
public final class WearableEffectGameEvents {
    private WearableEffectGameEvents() {}

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) {
            return;
        }
        int tick = player.tickCount;
        if (pathEquals(player.getItemBySlot(EquipmentSlot.LEGS), "slime_leggings")
                || pathEquals(player.getItemBySlot(EquipmentSlot.LEGS), "slime_steel_leggings")) {
            player.addEffect(new MobEffectInstance(MobEffects.SPEED, 25, 2, true, false));
        }
        if (pathEquals(player.getItemBySlot(EquipmentSlot.CHEST), "hazmat_chestplate")) {
            player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 25, 1, true, false));
        }
        for (EquipmentSlot slot :
                new EquipmentSlot[] {
                    EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
                }) {
            if (pathGlowstone(slot, player.getItemBySlot(slot))) {
                player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 25, 0, true, false));
            }
            if (pathRainbow(slot, player.getItemBySlot(slot))) {
                cycleRainbowPiece(player.getItemBySlot(slot), tick);
            }
        }
        if (pathEquals(player.getItemBySlot(EquipmentSlot.CHEST), "parachute") && player.isShiftKeyDown()) {
            player.setDeltaMovement(player.getDeltaMovement().x, -0.1, player.getDeltaMovement().z);
            player.fallDistance = 0f;
        }
        if (pathEquals(player.getItemBySlot(EquipmentSlot.HEAD), "solar_helmet")
                && player.level() instanceof ServerLevel level
                && level.canSeeSky(player.blockPosition())
                && level.getBrightness(net.minecraft.world.level.LightLayer.SKY, player.blockPosition()) > 10) {
            solarChargeRechargeables(player);
        }
        if (pathEquals(player.getItemBySlot(EquipmentSlot.CHEST), "bee_wings")
                && player.isFallFlying()
                && !player.onGround()
                && beeWingsNearSurface(player)) {
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60, 0, true, false));
            player.fallDistance = 0f;
        }
        if (pathEquals(player.getItemBySlot(EquipmentSlot.FEET), "bee_boots")
                || pathEquals(player.getItemBySlot(EquipmentSlot.FEET), "slime_boots")
                || pathEquals(player.getItemBySlot(EquipmentSlot.FEET), "slime_steel_boots")) {
            player.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, 10, 5, true, false));
        }
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide()) {
            return;
        }
        if (pathEquals(player.getItemBySlot(EquipmentSlot.FEET), "bee_boots")
                || pathEquals(player.getItemBySlot(EquipmentSlot.FEET), "slime_boots")
                || pathEquals(player.getItemBySlot(EquipmentSlot.FEET), "slime_steel_boots")) {
            event.setCanceled(true);
            player.fallDistance = 0f;
            return;
        }
        if (pathEquals(player.getItemBySlot(EquipmentSlot.FEET), "boots_of_the_stomper")) {
            float fallDist = (float) event.getDistance();
            event.setCanceled(true);
            player.fallDistance = 0f;
            player.setDeltaMovement(player.getDeltaMovement().x, 0.7, player.getDeltaMovement().z);
            AABB box = player.getBoundingBox().inflate(4);
            float damage = fallDist / 2f;
            for (LivingEntity nearby : player.level().getEntitiesOfClass(LivingEntity.class, box)) {
                if (nearby == player || !nearby.isAlive()) {
                    continue;
                }
                Vec3 knock = nearby.position().subtract(player.position());
                if (knock.lengthSqr() < 0.05) {
                    nearby.setDeltaMovement(nearby.getDeltaMovement().x, 1.0, nearby.getDeltaMovement().z);
                } else {
                    knock = knock.normalize().scale(1.4);
                    nearby.setDeltaMovement(knock.x, Math.max(0.4, knock.y + 1.4), knock.z);
                }
                nearby.hurt(player.damageSources().mobAttack(player), damage);
            }
        }
    }

    @SubscribeEvent
    public static void onDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        var source = event.getSource();
        if (pathEquals(player.getItemBySlot(EquipmentSlot.HEAD), "elytra_cap") && player.isFallFlying()) {
            if (source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypes.FLY_INTO_WALL)) {
                event.setCanceled(true);
            }
            return;
        }
        if (pathEquals(player.getItemBySlot(EquipmentSlot.FEET), "ender_boots")
                && isEnderPearlDamage(source)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onFarmlandTrample(BlockEvent.FarmlandTrampleEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        if (pathEquals(player.getItemBySlot(EquipmentSlot.FEET), "farmer_shoes")) {
            event.setCanceled(true);
        }
    }

    private static void solarChargeRechargeables(Player player) {
        chargeIfPresent(player, player.getItemBySlot(EquipmentSlot.HEAD));
        chargeIfPresent(player, player.getItemBySlot(EquipmentSlot.CHEST));
        chargeIfPresent(player, player.getItemBySlot(EquipmentSlot.LEGS));
        chargeIfPresent(player, player.getItemBySlot(EquipmentSlot.FEET));
        chargeIfPresent(player, player.getMainHandItem());
        chargeIfPresent(player, player.getOffhandItem());
    }

    private static void chargeIfPresent(Player player, ItemStack stack) {
        Optional<SlimefunItemId> id = LogicalItemStackBridge.fromItemStack(stack).slimefunId();
        if (id.isEmpty()) {
            return;
        }
        float capacity = 0f;
        if (JetpackSpec.isJetpack(id.get())) {
            capacity = JetpackSpec.get(id.get()).orElseThrow().capacity();
        } else if (JetBootsSpec.isJetBoots(id.get())) {
            capacity = JetBootsSpec.get(id.get()).orElseThrow().capacity();
        } else if (RechargeableItems.isRechargeable(id.get())) {
            capacity = (float) RechargeableItems.capacity(id.get()).orElse(0);
        }
        if (capacity <= 0) {
            return;
        }
        ItemCharge charge = JetpackGameEvents.readCharge(stack, capacity);
        if (charge.insert(2f) > 0) {
            JetpackGameEvents.writeCharge(stack, charge);
        }
    }

    private static boolean beeWingsNearSurface(Player player) {
        BlockPos feet = player.blockPosition();
        int maxDrop = 6;
        for (int i = 1; i <= maxDrop; i++) {
            if (player.level().getBlockState(feet.below(i)).canOcclude()) {
                return i <= 4;
            }
        }
        return false;
    }

    private static boolean isEnderPearlDamage(DamageSource source) {
        return source.is(DamageTypes.FALL)
                || source.is(DamageTypes.FLY_INTO_WALL)
                || source.is(DamageTypes.ENDER_PEARL);
    }

    private static void cycleRainbowPiece(ItemStack piece, int tick) {
        float hue = (tick % 160) / 160.0f;
        int color = hsvToRgb(hue, 0.9f, 1.0f);
        piece.set(DataComponents.DYED_COLOR, new DyedItemColor(color));
    }

    private static int hsvToRgb(float h, float s, float v) {
        float c = v * s;
        float x = c * (1 - Math.abs((h * 6) % 2 - 1));
        float m = v - c;
        int sector = (int) Math.floor(h * 6) % 6;
        float r;
        float g;
        float b;
        switch (sector) {
            case 0 -> {
                r = c;
                g = x;
                b = 0;
            }
            case 1 -> {
                r = x;
                g = c;
                b = 0;
            }
            case 2 -> {
                r = 0;
                g = c;
                b = x;
            }
            case 3 -> {
                r = 0;
                g = x;
                b = c;
            }
            case 4 -> {
                r = x;
                g = 0;
                b = c;
            }
            default -> {
                r = c;
                g = 0;
                b = x;
            }
        }
        int ri = Math.min(255, Math.max(0, (int) ((r + m) * 255)));
        int gi = Math.min(255, Math.max(0, (int) ((g + m) * 255)));
        int bi = Math.min(255, Math.max(0, (int) ((b + m) * 255)));
        return (ri << 16) | (gi << 8) | bi;
    }

    private static boolean pathGlowstone(EquipmentSlot slot, ItemStack stack) {
        String path = slot == EquipmentSlot.HEAD
                ? "glowstone_helmet"
                : slot == EquipmentSlot.CHEST
                        ? "glowstone_chestplate"
                        : slot == EquipmentSlot.LEGS ? "glowstone_leggings" : "glowstone_boots";
        return pathEquals(stack, path);
    }

    private static boolean pathRainbow(EquipmentSlot slot, ItemStack stack) {
        String path = slot == EquipmentSlot.HEAD
                ? "rainbow_helmet"
                : slot == EquipmentSlot.CHEST
                        ? "rainbow_chestplate"
                        : slot == EquipmentSlot.LEGS ? "rainbow_leggings" : "rainbow_boots";
        return pathEquals(stack, path);
    }

    private static boolean pathEquals(ItemStack stack, String path) {
        return LogicalItemStackBridge.fromItemStack(stack)
                .slimefunId()
                .filter(id -> path.equals(id.path()))
                .isPresent();
    }
}