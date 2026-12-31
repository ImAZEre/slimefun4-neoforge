package io.github.imazere.slimefun.bridge.gadget;

import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.bridge.inventory.LogicalItemStackBridge;
import io.github.imazere.slimefun.bridge.machine.MachineBlock;
import io.github.imazere.slimefun.registry.ModDataComponents;

/** Reinforced spawner placement and containment pick on repaired spawner blocks. */
@EventBusSubscriber(modid = Slimefun.MOD_ID)
public final class SpawnerGadgetGameEvents {
    private SpawnerGadgetGameEvents() {}

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onPlaceReinforced(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof Player player)) {
            return;
        }
        BlockState placed = event.getPlacedBlock();
        Optional<SlimefunItemId> id = slimefunBlockId(placed);
        if (id.filter(sf -> "reinforced_spawner".equals(sf.path())).isEmpty()) {
            return;
        }
        BlockPos pos = event.getPos();
        String mobId = mobIdFromHand(player);
        event.setCanceled(true);
        level.setBlock(pos, Blocks.SPAWNER.defaultBlockState(), 3);
        applySpawnerMob(level, pos, mobId);
    }

    @SubscribeEvent
    public static void onBreakReinforced(BreakBlockEvent event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        Player player = event.getPlayer();
        if (!"pickaxe_of_containment".equals(slimefunPath(player.getMainHandItem()))) {
            return;
        }
        BlockState state = event.getState();
        Optional<SlimefunItemId> blockId = slimefunBlockId(state);
        if (blockId.filter(id -> "reinforced_spawner".equals(id.path())).isEmpty()) {
            return;
        }
        event.setCanceled(true);
        if (event.getLevel() instanceof ServerLevel level) {
            BlockPos pos = event.getPos();
            String mobId = readStoredMob(level, pos);
            if (state.is(Blocks.SPAWNER)) {
                mobId = readVanillaSpawnerMob(level, pos, mobId);
            }
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            ItemStack broken = LogicalItemStackBridge.toItemStack(
                    LogicalItemStack.ofSlimefun(SlimefunItemId.parse("slimefun:broken_spawner"), 1));
            broken.set(ModDataComponents.BROKEN_SPAWNER_ENTITY.get(), mobId);
            net.minecraft.world.level.block.Block.popResource(level, pos, broken);
        }
    }

    static void applySpawnerMob(ServerLevel level, BlockPos pos, String mobId) {
        if (level.getBlockEntity(pos) instanceof SpawnerBlockEntity spawner) {
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(mobId));
            if (type != null) {
                spawner.setEntityId(type, level.getRandom());
            }
        }
    }

    private static String readVanillaSpawnerMob(ServerLevel level, BlockPos pos, String fallback) {
        if (level.getBlockEntity(pos) instanceof SpawnerBlockEntity spawner) {
            var display = spawner.getSpawner().getOrCreateDisplayEntity(level, pos);
            if (display != null) {
                return BuiltInRegistries.ENTITY_TYPE.getKey(display.getType()).toString();
            }
        }
        return fallback;
    }

    private static String readStoredMob(ServerLevel level, BlockPos pos) {
        String key = level.dimension().identifier()
                + "@"
                + pos.getX()
                + ","
                + pos.getY()
                + ","
                + pos.getZ();
        return Slimefun.api()
                .namedStorage()
                .loadMachineOwner(key + ":mob")
                .orElse("minecraft:zombie");
    }

    private static String mobIdFromHand(Player player) {
        for (ItemStack stack : new ItemStack[] {player.getMainHandItem(), player.getOffhandItem()}) {
            String stored = stack.get(ModDataComponents.BROKEN_SPAWNER_ENTITY.get());
            if (stored != null && !stored.isBlank()) {
                return stored;
            }
        }
        return "minecraft:zombie";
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

    private static String slimefunPath(ItemStack stack) {
        return LogicalItemStackBridge.fromItemStack(stack)
                .slimefunId()
                .map(SlimefunItemId::path)
                .orElse("");
    }
}