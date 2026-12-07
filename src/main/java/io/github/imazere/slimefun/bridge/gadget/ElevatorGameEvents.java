package io.github.imazere.slimefun.bridge.gadget;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.bridge.machine.MachineBlock;

/**
 * Elevator plate: right-click teleports to the next plate in the same column (shift = previous).
 */
@EventBusSubscriber(modid = Slimefun.MOD_ID)
public final class ElevatorGameEvents {
    private static final SlimefunItemId ELEVATOR = SlimefunItemId.parse("slimefun:elevator_plate");

    private ElevatorGameEvents() {}

    @SubscribeEvent
    public static void onRightClick(PlayerInteractEvent.RightClickBlock event) {
        Level level = event.getLevel();
        if (level.isClientSide()) {
            return;
        }
        BlockPos pos = event.getPos();
        if (!isElevator(level.getBlockState(pos))) {
            return;
        }
        Player player = event.getEntity();
        List<Integer> floors = scanColumn(level, pos);
        if (floors.size() < 2) {
            player.sendSystemMessage(Component.literal("§cNo other elevator floors in this column."));
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS_SERVER);
            return;
        }
        floors.sort(Comparator.naturalOrder());
        int current = pos.getY();
        int targetY;
        if (player.isShiftKeyDown()) {
            targetY = previousFloor(floors, current);
        } else {
            targetY = nextFloor(floors, current);
        }
        if (targetY == current) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS_SERVER);
            return;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.teleportTo(pos.getX() + 0.5, targetY + 1.0, pos.getZ() + 0.5);
            serverPlayer.sendSystemMessage(Component.literal("§aElevator → Y " + targetY));
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS_SERVER);
    }

    private static int nextFloor(List<Integer> floors, int current) {
        for (int y : floors) {
            if (y > current) {
                return y;
            }
        }
        return floors.getFirst();
    }

    private static int previousFloor(List<Integer> floors, int current) {
        for (int i = floors.size() - 1; i >= 0; i--) {
            int y = floors.get(i);
            if (y < current) {
                return y;
            }
        }
        return floors.getLast();
    }

    private static List<Integer> scanColumn(Level level, BlockPos origin) {
        List<Integer> floors = new ArrayList<>();
        int min = level.getMinY();
        int max = level.getMaxY();
        for (int y = min; y <= max; y++) {
            BlockPos at = new BlockPos(origin.getX(), y, origin.getZ());
            if (isElevator(level.getBlockState(at))) {
                floors.add(y);
            }
        }
        return floors;
    }

    private static boolean isElevator(BlockState state) {
        if (state.getBlock() instanceof MachineBlock machineBlock) {
            return ELEVATOR.equals(machineBlock.slimefunId());
        }
        Identifier key = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        SlimefunItemId candidate = new SlimefunItemId(key.getNamespace(), key.getPath());
        return ELEVATOR.equals(candidate);
    }
}
