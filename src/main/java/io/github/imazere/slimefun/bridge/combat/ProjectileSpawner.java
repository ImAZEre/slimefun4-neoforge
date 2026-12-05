package io.github.imazere.slimefun.bridge.combat;

import java.util.Objects;
import java.util.Optional;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

import io.github.imazere.slimefun.api.combat.ProjectileDefinition;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Spawns Minecraft projectiles tagged with a Slimefun projectile id in NeoForge persistent data.
 */
public final class ProjectileSpawner {
    public static final String NBT_PROJECTILE_ID = "slimefun_projectile_id";

    private ProjectileSpawner() {}

    /**
     * Spawns an arrow for {@code definition} from {@code shooter}'s eye toward their look vector.
     */
    public static Arrow spawnFromShooter(
            ServerLevel level, LivingEntity shooter, ProjectileDefinition definition) {
        Objects.requireNonNull(level, "level");
        Objects.requireNonNull(shooter, "shooter");
        Objects.requireNonNull(definition, "definition");

        Arrow arrow = new Arrow(level, shooter, shooter.getMainHandItem().copy(), null);
        Vec3 look = shooter.getLookAngle();
        float speed = definition.speed();
        arrow.shoot(look.x, look.y, look.z, speed, 0.0f);
        arrow.setBaseDamage(definition.baseDamage());
        tag(arrow, definition.id());
        level.addFreshEntity(arrow);
        return arrow;
    }

    /**
     * Spawns an arrow at an explicit origin / direction (launchers, turrets).
     */
    public static Arrow spawn(
            ServerLevel level,
            LivingEntity owner,
            ProjectileDefinition definition,
            double x,
            double y,
            double z,
            Vec3 direction) {
        Objects.requireNonNull(level, "level");
        Objects.requireNonNull(definition, "definition");
        Objects.requireNonNull(direction, "direction");

        Arrow arrow = owner == null
                ? new Arrow(level, x, y, z, net.minecraft.world.item.ItemStack.EMPTY, null)
                : new Arrow(level, owner, owner.getMainHandItem().copy(), null);
        if (owner == null) {
            arrow.setPos(x, y, z);
        } else {
            arrow.setPos(x, y, z);
        }
        Vec3 dir = direction.normalize();
        arrow.shoot(dir.x, dir.y, dir.z, definition.speed(), 0.0f);
        arrow.setBaseDamage(definition.baseDamage());
        tag(arrow, definition.id());
        level.addFreshEntity(arrow);
        return arrow;
    }

    public static void tag(Entity entity, SlimefunItemId projectileId) {
        Objects.requireNonNull(entity, "entity");
        Objects.requireNonNull(projectileId, "projectileId");
        CompoundTag data = entity.getPersistentData();
        data.putString(NBT_PROJECTILE_ID, projectileId.toString());
    }

    public static Optional<SlimefunItemId> readTaggedId(Entity entity) {
        Objects.requireNonNull(entity, "entity");
        CompoundTag data = entity.getPersistentData();
        return data.getString(NBT_PROJECTILE_ID).flatMap(raw -> {
            if (raw == null || raw.isBlank()) {
                return Optional.empty();
            }
            try {
                return Optional.of(SlimefunItemId.parse(raw));
            } catch (RuntimeException ex) {
                return Optional.empty();
            }
        });
    }

    public static Optional<SlimefunItemId> readTaggedId(Projectile projectile) {
        return readTaggedId((Entity) projectile);
    }
}
