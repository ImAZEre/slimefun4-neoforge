package io.github.imazere.slimefun.bridge.combat;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.catalog.gameplay.ArmorSetBindings;
import io.github.imazere.slimefun.api.catalog.gameplay.TalismanSpec;
import io.github.imazere.slimefun.api.catalog.gameplay.ArmorSetSpec;
import io.github.imazere.slimefun.api.catalog.gameplay.TalismanCombat;
import io.github.imazere.slimefun.api.catalog.gameplay.TalismanEffect;
import io.github.imazere.slimefun.api.combat.DamageContext;
import io.github.imazere.slimefun.api.combat.DamageType;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.bridge.inventory.LogicalItemStackBridge;

/**
 * NeoForge → {@link io.github.imazere.slimefun.api.combat.CombatRegistry} damage bridge,
 * including combat talisman procs, potion FX, and consumable decrement.
 */
@EventBusSubscriber(modid = Slimefun.MOD_ID)
public final class CombatGameEvents {
    private CombatGameEvents() {}

    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        Player attacker = event.getEntity();
        if (attacker.level().isClientSide()) {
            return;
        }
        if (!(event.getTarget() instanceof LivingEntity target)) {
            return;
        }
        String weaponPath =
                slimefunIdFromStack(attacker.getMainHandItem()).map(SlimefunItemId::path).orElse("");
        if ("staff_elemental_fire".equals(weaponPath)) {
            target.setRemainingFireTicks(400);
        }
        DamageContext context = new DamageContext(
                attacker.getUUID(),
                target.getUUID(),
                slimefunIdFromStack(attacker.getMainHandItem()).orElse(null),
                null,
                DamageType.MELEE,
                1.0f);
        TalismanCombat.tryActivate(context, collectTalismanIds(attacker), false, true)
                .ifPresent(act -> {
                    applyEffects(attacker, act.effects());
                    if (act.consumable()) {
                        consumeTalisman(attacker, act.talismanId());
                    }
                });
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide()) {
            return;
        }

        DamageSource source = event.getSource();
        Entity direct = source.getDirectEntity();
        Entity causing = source.getEntity();

        Optional<SlimefunItemId> weaponId = Optional.empty();
        Optional<SlimefunItemId> projectileId = Optional.empty();
        DamageType type = DamageType.OTHER;

        if (source.is(DamageTypes.DROWN)) {
            type = DamageType.DROWNING;
        } else if (source.is(DamageTypes.LAVA)) {
            type = DamageType.LAVA;
        } else if (source.is(DamageTypes.FALL)) {
            type = DamageType.FALL;
        } else if (source.is(DamageTypeTags.IS_FIRE)) {
            type = DamageType.FIRE;
        } else if (direct instanceof Projectile) {
            type = DamageType.PROJECTILE;
            projectileId = ProjectileSpawner.readTaggedId((Projectile) direct);
        } else if (causing instanceof LivingEntity) {
            type = DamageType.ENTITY_ATTACK;
        }

        if (causing instanceof Player player) {
            weaponId = slimefunIdFromStack(player.getMainHandItem());
        }

        DamageContext context = new DamageContext(
                causing != null ? causing.getUUID() : null,
                target.getUUID(),
                weaponId.orElse(null),
                projectileId.orElse(null),
                type,
                event.getAmount());

        if (direct instanceof Projectile projectile
                && projectile.getPersistentData().getBooleanOr("slimefun_icy", false)) {
            if (target instanceof net.minecraft.world.entity.LivingEntity living) {
                BuiltInRegistries.MOB_EFFECT
                        .get(Identifier.parse("minecraft:slowness"))
                        .ifPresent(h -> living.addEffect(new MobEffectInstance(h, 100, 10)));
                BuiltInRegistries.MOB_EFFECT
                        .get(Identifier.parse("minecraft:jump_boost"))
                        .ifPresent(h -> living.addEffect(new MobEffectInstance(h, 40, -10)));
            }
            if (causing instanceof Player shooter) {
                shooter.setTicksFrozen(Math.min(shooter.getTicksRequiredToFreeze() + 80, 200));
            }
        }

        if (target instanceof Player player) {
            collectWornArmor(player).forEach(context::addWornArmor);
            List<TalismanCombat.Activation> activations = TalismanCombat.tryActivateAll(
                    context,
                    collectTalismanIds(player),
                    player,
                    true,
                    causing instanceof Player);
            for (TalismanCombat.Activation act : activations) {
                applyEffects(player, act.effects());
                if (act.consumable()) {
                    consumeTalisman(player, act.talismanId());
                }
            }
            if (type == DamageType.PROJECTILE
                    && direct instanceof Projectile projectile
                    && !(projectile instanceof ThrownTrident)
                    && activations.stream()
                            .anyMatch(a ->
                                    "whirlwind_talisman".equals(a.talismanId().path()) && a.canceled())) {
                returnProjectile(player, projectile);
            }
        }

        boolean apply = Slimefun.api().combat().dispatchDamage(context);
        if (!apply || context.isCanceled()) {
            event.setAmount(0.0f);
            event.setCanceled(true);
            return;
        }
        event.setAmount(context.amount());
    }

    /** Upstream whirlwind: spawn a copy of the projectile flying back at the defender. */
    private static void returnProjectile(Player player, Projectile projectile) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 direction = player.getLookAngle().scale(2.0);
        var type = projectile.getType();
        var returned = type.create(level, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
        if (returned == null) {
            return;
        }
        returned.snapTo(
                player.getX() + direction.x,
                player.getEyeY() + direction.y,
                player.getZ() + direction.z,
                player.getYRot(),
                player.getXRot());
        if (returned instanceof Projectile returnedProjectile) {
            returnedProjectile.setOwner(projectile.getOwner());
            returnedProjectile.shoot(direction.x, direction.y, direction.z, (float) direction.length(), 1.0f);
            if (projectile instanceof AbstractArrow fired && returned instanceof AbstractArrow returnedArrow) {
                returnedArrow.pickup = fired.pickup;
                returnedArrow.setCritArrow(fired.isCritArrow());
            }
        }
        level.addFreshEntity(returned);
        projectile.discard();
    }

    public static void applyEffects(Player player, List<TalismanEffect> effects) {
        for (TalismanEffect effect : effects) {
            Optional<Holder.Reference<MobEffect>> holder =
                    BuiltInRegistries.MOB_EFFECT.get(Identifier.parse(effect.effectId()));
            if (holder.isEmpty()) {
                continue;
            }
            player.addEffect(new MobEffectInstance(
                    holder.get(), effect.durationTicks(), effect.amplifier(), false, true, true));
        }
    }

    public static void consumeTalisman(Player player, SlimefunItemId talismanId) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            Optional<SlimefunItemId> id = slimefunIdFromStack(stack);
            if (id.isPresent() && talismanId.equals(id.get())) {
                stack.shrink(1);
                return;
            }
        }
    }

    public static List<SlimefunItemId> collectWornArmor(Player player) {
        ArmorSetBindings.register(Slimefun.api());
        List<SlimefunItemId> ids = new ArrayList<>();
        for (net.minecraft.world.entity.EquipmentSlot slot :
                new net.minecraft.world.entity.EquipmentSlot[] {
                    net.minecraft.world.entity.EquipmentSlot.HEAD,
                    net.minecraft.world.entity.EquipmentSlot.CHEST,
                    net.minecraft.world.entity.EquipmentSlot.LEGS,
                    net.minecraft.world.entity.EquipmentSlot.FEET
                }) {
            slimefunIdFromStack(player.getItemBySlot(slot))
                    .filter(sf -> ArmorSetSpec.get(sf).isPresent())
                    .ifPresent(ids::add);
        }
        return ids;
    }

    public static List<SlimefunItemId> collectTalismanIds(Player player) {
        List<SlimefunItemId> ids = new ArrayList<>();
        for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
            slimefunIdFromStack(stack)
                    .filter(id -> TalismanSpec.get(id).isPresent())
                    .ifPresent(ids::add);
        }
        slimefunIdFromStack(player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD))
                .filter(id -> TalismanSpec.get(id).isPresent())
                .ifPresent(ids::add);
        slimefunIdFromStack(player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST))
                .filter(id -> TalismanSpec.get(id).isPresent())
                .ifPresent(ids::add);
        slimefunIdFromStack(player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.LEGS))
                .filter(id -> TalismanSpec.get(id).isPresent())
                .ifPresent(ids::add);
        slimefunIdFromStack(player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.FEET))
                .filter(id -> TalismanSpec.get(id).isPresent())
                .ifPresent(ids::add);
        slimefunIdFromStack(player.getOffhandItem())
                .filter(id -> TalismanSpec.get(id).isPresent())
                .ifPresent(ids::add);
        return ids;
    }

    private static Optional<SlimefunItemId> slimefunIdFromStack(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return Optional.empty();
        }
        return LogicalItemStackBridge.fromItemStack(stack).slimefunId();
    }
}