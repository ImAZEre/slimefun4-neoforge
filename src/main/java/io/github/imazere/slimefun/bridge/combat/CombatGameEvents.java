package io.github.imazere.slimefun.bridge.combat;

import java.util.Optional;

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
import io.github.imazere.slimefun.api.combat.DamageContext;
import io.github.imazere.slimefun.api.combat.DamageType;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.bridge.inventory.LogicalItemStackBridge;

/**
 * NeoForge → {@link io.github.imazere.slimefun.api.combat.CombatRegistry} damage bridge.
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

        if (direct instanceof Projectile projectile) {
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

        boolean apply = Slimefun.api().combat().dispatchDamage(context);
        if (!apply || context.isCanceled()) {
            event.setAmount(0.0f);
            event.setCanceled(true);
            return;
        }
        event.setAmount(context.amount());
    }

    private static Optional<SlimefunItemId> slimefunIdFromStack(ItemStack stack) {
        return LogicalItemStackBridge.fromItemStack(stack).slimefunId();
    }
}
