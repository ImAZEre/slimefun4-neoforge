package io.github.imazere.slimefun.bridge.combat;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.catalog.gameplay.TalismanCombat;
import io.github.imazere.slimefun.api.combat.DamageContext;
import io.github.imazere.slimefun.api.combat.DamageType;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.bridge.inventory.LogicalItemStackBridge;

/**
 * NeoForge → {@link io.github.imazere.slimefun.api.combat.CombatRegistry} damage bridge,
 * including combat talisman procs for players carrying matching talismans.
 */
@EventBusSubscriber(modid = Slimefun.MOD_ID)
public final class CombatGameEvents {
    private CombatGameEvents() {}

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

        if (target instanceof Player player) {
            TalismanCombat.tryActivate(
                    context, collectTalismanIds(player), true, causing instanceof Player);
        }

        boolean apply = Slimefun.api().combat().dispatchDamage(context);
        if (!apply || context.isCanceled()) {
            event.setAmount(0.0f);
            event.setCanceled(true);
            return;
        }
        event.setAmount(context.amount());
    }

    private static List<SlimefunItemId> collectTalismanIds(Player player) {
        List<SlimefunItemId> ids = new ArrayList<>();
        for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
            slimefunIdFromStack(stack).ifPresent(ids::add);
        }
        slimefunIdFromStack(player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD))
                .ifPresent(ids::add);
        slimefunIdFromStack(player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST))
                .ifPresent(ids::add);
        slimefunIdFromStack(player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.LEGS))
                .ifPresent(ids::add);
        slimefunIdFromStack(player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.FEET))
                .ifPresent(ids::add);
        slimefunIdFromStack(player.getOffhandItem()).ifPresent(ids::add);
        return ids;
    }

    private static Optional<SlimefunItemId> slimefunIdFromStack(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return Optional.empty();
        }
        return LogicalItemStackBridge.fromItemStack(stack).slimefunId();
    }
}
