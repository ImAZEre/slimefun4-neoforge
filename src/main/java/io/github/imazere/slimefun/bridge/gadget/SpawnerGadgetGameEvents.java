package io.github.imazere.slimefun.bridge.gadget;

import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.entity.EntityType;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.UseItemOnBlockEvent;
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
    static final String REINFORCED_SPAWNER_MARKER = "reinforced-spawner";

    private SpawnerGadgetGameEvents() {}

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void placeReinforcedSpawnerItem(UseItemOnBlockEvent event) {
        if (event.getSide().isClient()) {
            return;
        }
        if (event.getUsePhase() != UseItemOnBlockEvent.UsePhase.ITEM_BEFORE_BLOCK) {
            return;
        }
        ItemStack stack = event.getItemStack();
        if (!"reinforced_spawner".equals(slimefunPath(stack))) {
            return;
        }
        UseOnContext ctx = event.getUseOnContext();
        Level level = ctx.getLevel();
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        BlockPos placePos = ctx.getClickedPos().relative(ctx.getClickedFace());
        if (!level.getBlockState(placePos).canBeReplaced()) {
            return;
        }
        String mobId = mobIdFromStack(stack);
        event.cancelWithResult(InteractionResult.SUCCESS_SERVER);
        serverLevel.setBlock(placePos, Blocks.SPAWNER.defaultBlockState(), 3);
        applySpawnerMob(serverLevel, placePos, mobId);
        markReinforcedSpawner(serverLevel, placePos);
        Player player = event.getPlayer();
        if (player != null && !player.getAbilities().instabuild) {
            ItemStack hand = player.getItemInHand(ctx.getHand());
            if (hand == stack) {
                hand.shrink(1);
            }
        }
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
            dropSpawnerPick(level, event.getPos(), state, readStoredMob(level, event.getPos()), true);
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

    static boolean isReinforcedSpawner(ServerLevel level, BlockPos pos) {
        return Slimefun.api()
                .namedStorage()
                .loadMachineOwner(spawnerLocationKey(level, pos))
                .filter(REINFORCED_SPAWNER_MARKER::equals)
                .isPresent();
    }

    static void markReinforcedSpawner(ServerLevel level, BlockPos pos) {
        Slimefun.api().namedStorage().saveMachineOwner(spawnerLocationKey(level, pos), REINFORCED_SPAWNER_MARKER);
    }

    static void clearSpawnerMarker(ServerLevel level, BlockPos pos) {
        Slimefun.api().namedStorage().saveMachineOwner(spawnerLocationKey(level, pos), "");
    }

    static String spawnerLocationKey(ServerLevel level, BlockPos pos) {
        return level.dimension().identifier() + "@" + pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }

    static String readMobFromSpawner(ServerLevel level, BlockPos pos, String fallback) {
        if (level.getBlockEntity(pos) instanceof SpawnerBlockEntity spawner) {
            var display = spawner.getSpawner().getOrCreateDisplayEntity(level, pos);
            if (display != null) {
                return BuiltInRegistries.ENTITY_TYPE.getKey(display.getType()).toString();
            }
        }
        return fallback;
    }

    static void dropSpawnerPick(
            ServerLevel level, BlockPos pos, BlockState state, String mobId, boolean reinforcedMachineBlock) {
        if (state.is(Blocks.SPAWNER)) {
            mobId = readMobFromSpawner(level, pos, mobId);
        }
        boolean reinforced = reinforcedMachineBlock || isReinforcedSpawner(level, pos);
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        clearSpawnerMarker(level, pos);
        String itemPath = reinforced ? "reinforced_spawner" : "broken_spawner";
        ItemStack drop = LogicalItemStackBridge.toItemStack(
                LogicalItemStack.ofSlimefun(SlimefunItemId.parse("slimefun:" + itemPath), 1));
        drop.set(ModDataComponents.BROKEN_SPAWNER_ENTITY.get(), mobId);
        net.minecraft.world.level.block.Block.popResource(level, pos, drop);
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

    private static String mobIdFromStack(ItemStack stack) {
        String stored = stack.get(ModDataComponents.BROKEN_SPAWNER_ENTITY.get());
        if (stored != null && !stored.isBlank()) {
            return stored;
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