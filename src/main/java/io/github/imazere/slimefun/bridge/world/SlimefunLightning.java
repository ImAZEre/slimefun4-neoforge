package io.github.imazere.slimefun.bridge.world;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.phys.Vec3;

/** Visual-only lightning (upstream {@code World#strikeLightningEffect}). */
public final class SlimefunLightning {
    private SlimefunLightning() {}

    public static void strikeEffect(ServerLevel level, Vec3 position) {
        LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
        if (bolt == null) {
            return;
        }
        bolt.setPos(position.x, position.y, position.z);
        bolt.setVisualOnly(true);
        level.addFreshEntity(bolt);
    }

    public static void strikeEffect(ServerLevel level, BlockPos position) {
        strikeEffect(level, Vec3.atCenterOf(position));
    }
}