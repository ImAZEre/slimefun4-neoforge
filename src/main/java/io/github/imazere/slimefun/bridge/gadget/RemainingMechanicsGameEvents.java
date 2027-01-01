package io.github.imazere.slimefun.bridge.gadget;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.util.Prediction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.combat.DamageType;
import io.github.imazere.slimefun.api.combat.ProjectileDefinition;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.machine.MachineLocation;
import io.github.imazere.slimefun.bridge.combat.ProjectileSpawner;
import io.github.imazere.slimefun.bridge.inventory.LogicalItemStackBridge;
import io.github.imazere.slimefun.bridge.machine.MachineBlock;

/**
 * Leftover base mechanics: bows, soulbound keep, armor set bonuses, specialty tools, rainbow cycle,
 * wither-proof blocks, GPS transmitter ownership.
 */
@EventBusSubscriber(modid = Slimefun.MOD_ID)
public final class RemainingMechanicsGameEvents {
    private static final TagKey<Block> SMELTERS_PICKAXE_BLOCKS =
            TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(Slimefun.MOD_ID, "smelters_pickaxe_blocks"));
    private static final SlimefunItemId EXPLOSIVE_BOW = SlimefunItemId.parse("slimefun:explosive_bow");
    private static final SlimefunItemId ICY_BOW = SlimefunItemId.parse("slimefun:icy_bow");
    private static final Set<String> WITHER_BREAK_CANCEL =
            Set.of("wither_proof_glass", "wither_proof_obsidian");
    private static final Set<String> EXPLOSION_SKIP =
            Set.of("wither_proof_glass", "wither_proof_obsidian", "hardened_glass");
    private static boolean projectilesRegistered;

    private RemainingMechanicsGameEvents() {}

    private static void ensureProjectiles() {
        if (projectilesRegistered) {
            return;
        }
        projectilesRegistered = true;
        try {
            Slimefun.api()
                    .combat()
                    .registerProjectile(ProjectileDefinition.builder(id("explosive_arrow"))
                            .sourceItem(EXPLOSIVE_BOW)
                            .baseDamage(6.0f)
                            .speed(2.2f)
                            .damageType(DamageType.EXPLOSION)
                            .build());
            Slimefun.api()
                    .combat()
                    .registerProjectile(ProjectileDefinition.builder(id("icy_arrow"))
                            .sourceItem(ICY_BOW)
                            .baseDamage(4.0f)
                            .speed(2.0f)
                            .damageType(DamageType.PROJECTILE)
                            .build());
        } catch (RuntimeException ignored) {
            // already registered / api unavailable in tests
        }
    }

    @SubscribeEvent
    public static void onBowShoot(net.neoforged.neoforge.event.entity.player.ArrowLooseEvent event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        ensureProjectiles();
        Player player = event.getEntity();
        ItemStack bow = event.getBow();
        Optional<SlimefunItemId> bowId = LogicalItemStackBridge.fromItemStack(bow).slimefunId();
        if (bowId.isEmpty()) {
            return;
        }
        if (!(event.getLevel() instanceof ServerLevel serverLevel)) {
            return;
        }
        if (EXPLOSIVE_BOW.equals(bowId.get())) {
            var def = Slimefun.api().combat().getProjectile(id("explosive_arrow"));
            def.ifPresent(d -> {
                var arrow = ProjectileSpawner.spawnFromShooter(serverLevel, player, d);
                arrow.getPersistentData().putBoolean("slimefun_explosive", true);
            });
            event.setCanceled(true);
        } else if (ICY_BOW.equals(bowId.get())) {
            var def = Slimefun.api().combat().getProjectile(id("icy_arrow"));
            def.ifPresent(d -> {
                var arrow = ProjectileSpawner.spawnFromShooter(serverLevel, player, d);
                arrow.getPersistentData().putBoolean("slimefun_icy", true);
            });
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onProjectileHit(net.neoforged.neoforge.event.entity.ProjectileImpactEvent event) {
        Projectile projectile = event.getProjectile();
        if (projectile.level().isClientSide()) {
            return;
        }
        if (projectile.getPersistentData().getBooleanOr("slimefun_explosive", false)
                && projectile.level() instanceof ServerLevel serverLevel) {
            serverLevel.explode(
                    projectile,
                    projectile.getX(),
                    projectile.getY(),
                    projectile.getZ(),
                    2.0f,
                    false,
                    Level.ExplosionInteraction.TNT);
            projectile.discard();
            return;
        }
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        if (!event.isWasDeath()) {
            return;
        }
        Player original = event.getOriginal();
        Player clone = event.getEntity();
        List<ItemStack> keep = new ArrayList<>();
        for (int i = 0; i < original.getInventory().getContainerSize(); i++) {
            ItemStack stack = original.getInventory().getItem(i);
            if (isSoulbound(stack)) {
                keep.add(stack.copy());
                original.getInventory().setItem(i, ItemStack.EMPTY);
            }
        }
        for (ItemStack stack : keep) {
            if (!clone.getInventory().add(stack)) {
                clone.drop(stack, false, net.minecraft.util.Prediction.PREDICTED);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide() || player.tickCount % 40 != 0) {
            return;
        }
        // Infused magnet
        ItemStack off = player.getOffhandItem();
        ItemStack main = player.getMainHandItem();
        if (pathEquals(main, "infused_magnet") || pathEquals(off, "infused_magnet")) {
            AABB box = player.getBoundingBox().inflate(5);
            for (ItemEntity item : player.level().getEntitiesOfClass(ItemEntity.class, box)) {
                item.setPickUpDelay(0);
                item.playerTouch(player);
            }
        }
    }

    @SubscribeEvent
    public static void onBreak(BreakBlockEvent event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        Player player = event.getPlayer();
        ItemStack stack = player.getMainHandItem();
        Optional<SlimefunItemId> id = LogicalItemStackBridge.fromItemStack(stack).slimefunId();
        if (id.isEmpty()) {
            return;
        }
        String path = id.get().path();
        if (!(event.getLevel() instanceof ServerLevel serverLevel)) {
            return;
        }
        BlockPos origin = event.getPos();
        if ("lumber_axe".equals(path)) {
            chopTree(serverLevel, origin, player, 32);
        } else if ("smelters_pickaxe".equals(path)) {
            BlockState state = event.getState();
            if (!state.is(SMELTERS_PICKAXE_BLOCKS)) {
                return;
            }
            List<ItemStack> drops = Block.getDrops(state, serverLevel, origin, null, player, stack);
            event.setCanceled(true);
            serverLevel.setBlock(origin, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            for (ItemStack drop : drops) {
                if (drop.isEmpty()) {
                    continue;
                }
                ItemStack smelted = smeltDrop(serverLevel, drop);
                if (!player.getInventory().add(smelted)) {
                    player.drop(smelted, false, Prediction.PREDICTED);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onRightClick(PlayerInteractEvent.RightClickItem event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) {
            return;
        }
        ItemStack stack = event.getItemStack();
        Optional<SlimefunItemId> id = LogicalItemStackBridge.fromItemStack(stack).slimefunId();
        if (id.isEmpty()) {
            return;
        }
        String path = id.get().path();
        if ("grappling_hook".equals(path)) {
            Vec3 look = player.getLookAngle().scale(2.5);
            player.setDeltaMovement(player.getDeltaMovement().add(look));
            event.setCanceled(true);
        } else if ("scroll_of_dimensional_teleposition".equals(path) && player.level() instanceof ServerLevel level) {
            int range = 10;
            AABB box = player.getBoundingBox().inflate(range);
            for (var entity : level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, box)) {
                if (entity == player || entity instanceof net.minecraft.world.entity.decoration.ArmorStand) {
                    continue;
                }
                entity.setYRot(entity.getYRot() + 180.0F);
                entity.yRotO += 180.0F;
            }
            stack.shrink(1);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Level level = event.getLevel();
        if (level.isClientSide()) {
            return;
        }
        // Claim GPS transmitter ownership when a player interacts while sneaking with empty hand.
        BlockState state = level.getBlockState(event.getPos());
        Optional<SlimefunItemId> blockId = slimefunBlockId(state);
        if (blockId.filter(id -> "reinforced_spawner".equals(id.path())).isPresent()) {
            Player player = event.getEntity();
            ItemStack held = event.getItemStack();
            Optional<SlimefunItemId> heldId = LogicalItemStackBridge.fromItemStack(held).slimefunId();
            if (heldId.filter(id -> "broken_spawner".equals(id.path())).isPresent()
                    && level instanceof ServerLevel serverLevel) {
                String mobId = held.get(io.github.imazere.slimefun.registry.ModDataComponents.BROKEN_SPAWNER_ENTITY.get());
                if (mobId == null || mobId.isBlank()) {
                    mobId = "minecraft:zombie";
                }
                BlockPos pos = event.getPos();
                serverLevel.setBlock(pos, Blocks.SPAWNER.defaultBlockState(), 3);
                SpawnerGadgetGameEvents.applySpawnerMob(serverLevel, pos, mobId);
                String key = serverLevel.dimension().identifier()
                        + "@"
                        + pos.getX()
                        + ","
                        + pos.getY()
                        + ","
                        + pos.getZ();
                Slimefun.api().namedStorage().saveMachineOwner(key + ":mob", mobId);
                held.shrink(1);
            }
            event.setCanceled(true);
            return;
        }
        if (blockId.isPresent() && blockId.get().path().startsWith("gps_transmitter")) {
            Player player = event.getEntity();
            if (player.isShiftKeyDown()) {
                MachineLocation loc = MachineLocation.of(
                        level.dimension().identifier().toString(),
                        event.getPos().getX(),
                        event.getPos().getY(),
                        event.getPos().getZ());
                String key = loc.dimension().orElse("minecraft:overworld")
                        + "@"
                        + loc.x().orElse(0)
                        + ","
                        + loc.y().orElse(0)
                        + ","
                        + loc.z().orElse(0);
                Slimefun.api().namedStorage().saveMachineOwner(key, player.getUUID().toString());
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§aGPS transmitter linked."));
                event.setCanceled(true);
            }
        }
        ItemStack held = event.getItemStack();
        Optional<SlimefunItemId> tool = LogicalItemStackBridge.fromItemStack(held).slimefunId();
    }

    @SubscribeEvent
    public static void onWitherDestroyBlock(
            net.neoforged.neoforge.event.entity.living.LivingDestroyBlockEvent event) {
        if (!(event.getEntity() instanceof net.minecraft.world.entity.boss.wither.WitherBoss)) {
            return;
        }
        BlockState state = event.getState();
        Optional<SlimefunItemId> id = slimefunBlockId(state);
        if (id.filter(sf -> WITHER_BREAK_CANCEL.contains(sf.path())).isPresent()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate event) {
        event.getAffectedBlocks()
                .removeIf(pos -> {
                    BlockState state = event.getLevel().getBlockState(pos);
                    Optional<SlimefunItemId> id = slimefunBlockId(state);
                    return id.filter(sf -> EXPLOSION_SKIP.contains(sf.path())).isPresent();
                });
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel serverLevel) || serverLevel.getGameTime() % 20 != 0) {
            return;
        }
        // Rainbow BoundBlocks cannot recolor without multi-block CMD; pulse cycling dust so players see the cycle.
        float hue = (serverLevel.getGameTime() % 160) / 160.0f;
        int color = hsvToRgb(hue, 0.9f, 1.0f);
        var dust = new net.minecraft.core.particles.DustParticleOptions(color, 1.0f);
        String dim = serverLevel.dimension().identifier().toString();
        for (var placed : Slimefun.api().worldMachines().all()) {
            if (!placed.itemId().path().startsWith("rainbow_")) {
                continue;
            }
            if (!dim.equals(placed.location().dimension().orElse(""))) {
                continue;
            }
            BlockPos pos = new BlockPos(
                    placed.location().x().orElse(0),
                    placed.location().y().orElse(64),
                    placed.location().z().orElse(0));
            serverLevel.sendParticles(dust, pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5, 3, 0.25, 0.1, 0.25, 0.0);
        }
    }

    /** Compact HSV→RGB24 for rainbow dust (avoids AWT). */
    private static int hsvToRgb(float h, float s, float v) {
        float c = v * s;
        float x = c * (1 - Math.abs((h * 6) % 2 - 1));
        float m = v - c;
        float r;
        float g;
        float b;
        int sector = (int) Math.floor(h * 6) % 6;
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

    private static void chopTree(ServerLevel level, BlockPos origin, Player player, int budget) {
        List<BlockPos> open = new ArrayList<>();
        open.add(origin);
        int broken = 0;
        while (!open.isEmpty() && broken < budget) {
            BlockPos pos = open.remove(open.size() - 1);
            BlockState state = level.getBlockState(pos);
            if (!state.is(BlockTags.LOGS) && !state.is(BlockTags.LEAVES)) {
                continue;
            }
            level.destroyBlock(pos, true, player);
            broken++;
            for (DirectionOffset offset : DirectionOffset.CARDINAL_UP) {
                open.add(pos.offset(offset.dx(), offset.dy(), offset.dz()));
            }
        }
    }

    private record DirectionOffset(int dx, int dy, int dz) {
        private static final DirectionOffset[] CARDINAL_UP = {
            new DirectionOffset(1, 0, 0),
            new DirectionOffset(-1, 0, 0),
            new DirectionOffset(0, 1, 0),
            new DirectionOffset(0, 0, 1),
            new DirectionOffset(0, 0, -1),
            new DirectionOffset(1, 1, 0),
            new DirectionOffset(-1, 1, 0),
            new DirectionOffset(0, 1, 1),
            new DirectionOffset(0, 1, -1)
        };
    }

    private static boolean isSoulbound(ItemStack stack) {
        if (Boolean.TRUE.equals(stack.get(io.github.imazere.slimefun.registry.ModDataComponents.RUNE_SOULBOUND.get()))) {
            return true;
        }
        Optional<SlimefunItemId> id = LogicalItemStackBridge.fromItemStack(stack).slimefunId();
        return id.filter(sf -> sf.path().startsWith("soulbound_") || "bound_backpack".equals(sf.path()))
                .isPresent();
    }

    private static boolean wearing(Player player, String... paths) {
        for (String path : paths) {
            if (!pathEquals(player.getItemBySlot(slotFor(path)), path)) {
                return false;
            }
        }
        return true;
    }

    private static EquipmentSlot slotFor(String path) {
        if (path.contains("helmet")) {
            return EquipmentSlot.HEAD;
        }
        if (path.contains("chest") || path.contains("suit")) {
            return EquipmentSlot.CHEST;
        }
        if (path.contains("leg")) {
            return EquipmentSlot.LEGS;
        }
        return EquipmentSlot.FEET;
    }

    private static boolean pathEquals(ItemStack stack, String path) {
        return LogicalItemStackBridge.fromItemStack(stack)
                .slimefunId()
                .filter(id -> path.equals(id.path()))
                .isPresent();
    }

    private static Optional<SlimefunItemId> slimefunBlockId(BlockState state) {
        if (state.getBlock() instanceof MachineBlock machine) {
            return Optional.of(machine.slimefunId());
        }
        Identifier key = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        SlimefunItemId candidate = new SlimefunItemId(key.getNamespace(), key.getPath());
        try {
            if (Slimefun.getInstance().itemBridge().isBound(candidate)) {
                return Optional.of(candidate);
            }
        } catch (IllegalStateException ignored) {
            // tests
        }
        return Optional.empty();
    }

    private static SlimefunItemId id(String path) {
        return SlimefunItemId.parse("slimefun:" + path);
    }

    private static ItemStack smeltDrop(ServerLevel level, ItemStack drop) {
        return level.getServer()
                .getRecipeManager()
                .getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(drop), level)
                .map(holder -> holder.value().assemble(new SingleRecipeInput(drop)))
                .orElse(drop.copy());
    }
}
