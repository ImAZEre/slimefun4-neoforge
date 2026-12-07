package io.github.imazere.slimefun.bridge.gadget;

import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.machine.MachineLocation;
import io.github.imazere.slimefun.api.machine.PlacedMachine;
import io.github.imazere.slimefun.api.network.WirelessEndpoint;
import io.github.imazere.slimefun.bridge.machine.MachineBlockEntity;

/**
 * Shift-right-click cargo nodes to cycle frequency channel 0–15 (upstream Cargo Net).
 */
@EventBusSubscriber(modid = Slimefun.MOD_ID)
public final class CargoFrequencyGameEvents {
    private CargoFrequencyGameEvents() {}

    @SubscribeEvent
    public static void onRightClick(PlayerInteractEvent.RightClickBlock event) {
        Level level = event.getLevel();
        if (level.isClientSide()) {
            return;
        }
        Player player = event.getEntity();
        if (!player.isShiftKeyDown()) {
            return;
        }
        BlockPos pos = event.getPos();
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof MachineBlockEntity machine)) {
            return;
        }
        String path = machine.slimefunId().path();
        if (!path.contains("cargo") && !path.equals("reactor_access_port") && !path.equals("trash_can_block")
                && !path.equals("output_chest")
                && !path.equals("infused_hopper")
                && !path.startsWith("android_interface")) {
            return;
        }
        MachineLocation loc = MachineLocation.of(
                level.dimension().identifier().toString(), pos.getX(), pos.getY(), pos.getZ());
        machine.ensureAttached();
        Optional<PlacedMachine> placed = Slimefun.api().worldMachines().get(loc);
        if (placed.isEmpty()) {
            return;
        }
        Optional<WirelessEndpoint> endpoint = placed.get().wireless();
        if (endpoint.isEmpty()) {
            return;
        }
        int next = Math.floorMod(endpoint.get().frequency() + 1, 16);
        endpoint.get().setFrequency(next);
        endpoint.get().unbindChannel();
        String key = loc.dimension().orElse("minecraft:overworld")
                + "@"
                + loc.x().orElse(0)
                + ","
                + loc.y().orElse(0)
                + ","
                + loc.z().orElse(0);
        Slimefun.api().namedStorage().saveCargoFrequency(key, next);
        player.sendSystemMessage(Component.literal("§aCargo frequency: §e" + next));
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS_SERVER);
    }
}
