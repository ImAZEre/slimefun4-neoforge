package io.github.imazere.slimefun.bridge.combat;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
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
        Optional<io.github.imazere.slimefun.api.catalog.gameplay.TalismanCombat.Activation> activation =
                TalismanCombat.tryActivate(
                        context, collectTalismanIds(attacker), false, true);
        activation.ifPresent(act -> {
            if ("ender_talisman".equals(act.talismanId().path())) {
                for (TalismanEffect effect : act.effects()) {
                    Optional<Holder.Reference<MobEffect>> holder =
                            BuiltInRegistries.MOB_EFFECT.get(Identifier.parse(effect.effectId()));
                    holder.ifPresent(h -> target.addEffect(new MobEffectInstance(
                            h, effect.durationTicks(), effect.amplifier(), false, true, true)));
                }
                if (act.consumable()) {
                    consumeTalisman(attacker, act.talismanId());
                }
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

        if (source.is(DamageTypeTags.IS_FIRE)) {
            type = DamageType.FIRE;
        } else if (direct instanceof Projectile projectile) {
            type = DamageType.PROJECTILE;
            projectileId = ProjectileSpawner.readTaggedId(projectile);
        } else if (causing instanceof Player) {
            type = DamageType.MELEE;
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
            Optional<TalismanCombat.Activation> activation = TalismanCombat.tryActivate(
                    context, collectTalismanIds(player), true, causing instanceof Player);
            activation.ifPresent(act -> {
                applyEffects(player, act.effects());
                if (act.consumable()) {
                    consumeTalisman(player, act.talismanId());
                }
            });
        }

        boolean apply = Slimefun.api().combat().dispatchDamage(context);
        if (!apply || context.isCanceled()) {
            event.setAmount(0.0f);
            event.setCanceled(true);
            return;
        }
        event.setAmount(context.amount());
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
        var ender = player.getEnderChestInventory();
        for (int i = 0; i < ender.getContainerSize(); i++) {
            slimefunIdFromStack(ender.getItem(i))
                    .filter(id -> TalismanSpec.get(id).isPresent())
                    .ifPresent(ids::add);
        }
        return ids;
    }

    private static Optional<SlimefunItemId> slimefunIdFromStack(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return Optional.empty();
        }
        return LogicalItemStackBridge.fromItemStack(stack).slimefunId();
    }
}
