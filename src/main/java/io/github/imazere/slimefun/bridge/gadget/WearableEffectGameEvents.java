package io.github.imazere.slimefun.bridge.gadget;

import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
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
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.catalog.gameplay.JetBootsSpec;
import io.github.imazere.slimefun.api.catalog.gameplay.JetpackSpec;
import io.github.imazere.slimefun.api.item.ItemCharge;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.bridge.inventory.LogicalItemStackBridge;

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
        if (pathEquals(player.getItemBySlot(EquipmentSlot.FEET), "farmer_shoes")) {
            BlockPos below = player.blockPosition().below();
            if (player.level().getBlockState(below).is(Blocks.DIRT)) {
                player.level().setBlock(below, Blocks.FARMLAND.defaultBlockState(), 2);
            }
        }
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
            Vec3 motion = player.getDeltaMovement();
            player.setDeltaMovement(motion.x, Math.max(motion.y, -0.1), motion.z);
        }
        if (pathEquals(player.getItemBySlot(EquipmentSlot.HEAD), "solar_helmet")
                && player.level() instanceof ServerLevel level
                && level.canSeeSky(player.blockPosition())
                && level.getBrightness(net.minecraft.world.level.LightLayer.SKY, player.blockPosition()) > 10) {
            solarChargeRechargeables(player);
        }
        if (pathEquals(player.getItemBySlot(EquipmentSlot.CHEST), "bee_wings") && !player.onGround()) {
            if (player.getDeltaMovement().y < 0 && player.getY() - Math.floor(player.getY()) < 1.5) {
                player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 10, 0, true, false));
            }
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
        if (pathEquals(player.getItemBySlot(EquipmentSlot.FEET), "boots_of_the_stomper") && event.getDistance() >= 3f) {
            AABB box = player.getBoundingBox().inflate(3);
            for (LivingEntity nearby : player.level().getEntitiesOfClass(LivingEntity.class, box)) {
                if (nearby == player) {
                    continue;
                }
                nearby.hurt(player.damageSources().mobAttack(player), (float) event.getDistance());
            }
        }
    }

    @SubscribeEvent
    public static void onDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        var source = event.getSource();
        if (pathEquals(player.getItemBySlot(EquipmentSlot.HEAD), "elytra_cap")
                && player.isFallFlying()
                && source.is(DamageTypeTags.IS_FALL)) {
            event.setCanceled(true);
            return;
        }
        if (pathEquals(player.getItemBySlot(EquipmentSlot.FEET), "ender_boots")
                && (source.is(DamageTypes.FALL) || source.is(DamageTypes.FLY_INTO_WALL))) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onFarmlandStep(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        Player player = event.getEntity();
        if (!pathEquals(player.getItemBySlot(EquipmentSlot.FEET), "farmer_shoes")) {
            return;
        }
        BlockPos below = event.getPos();
        if (!event.getLevel().getBlockState(below).is(Blocks.FARMLAND)) {
            below = below.below();
        }
        BlockState farmland = event.getLevel().getBlockState(below);
        if (farmland.is(Blocks.FARMLAND)) {
            event.getLevel().setBlock(below, farmland, 3);
        }
    }

    private static void solarChargeRechargeables(Player player) {
        chargeJetIfPresent(player, player.getItemBySlot(EquipmentSlot.CHEST));
        chargeJetIfPresent(player, player.getItemBySlot(EquipmentSlot.FEET));
        chargeJetIfPresent(player, player.getMainHandItem());
        chargeJetIfPresent(player, player.getOffhandItem());
    }

    private static void chargeJetIfPresent(Player player, ItemStack stack) {
        Optional<SlimefunItemId> id = LogicalItemStackBridge.fromItemStack(stack).slimefunId();
        if (id.isEmpty()) {
            return;
        }
        if (JetpackSpec.isJetpack(id.get())) {
            JetpackSpec spec = JetpackSpec.get(id.get()).orElseThrow();
            ItemCharge charge = JetpackGameEvents.readCharge(stack, spec.capacity());
            if (charge.insert(2f) > 0) {
                JetpackGameEvents.writeCharge(stack, charge);
            }
        } else if (JetBootsSpec.isJetBoots(id.get())) {
            JetBootsSpec spec = JetBootsSpec.get(id.get()).orElseThrow();
            ItemCharge charge = JetpackGameEvents.readCharge(stack, spec.capacity());
            if (charge.insert(2f) > 0) {
                JetpackGameEvents.writeCharge(stack, charge);
            }
        }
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