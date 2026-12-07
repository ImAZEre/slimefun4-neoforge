package io.github.imazere.slimefun.bridge.machine;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.BlockEntityTypeAddBlocksEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.registry.ModBlockEntities;

/**
 * Server tick → machine scheduler, valid-block injection, and energy/item capability registration.
 */
@EventBusSubscriber(modid = Slimefun.MOD_ID)
public final class MachineGameEvents {
    private MachineGameEvents() {}

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        Slimefun.api().ticker().runTick();
        // Charging bench / machine logic mutate BlockMenu; push charge into ItemStacks for open GUIs.
        MachineBlockEntity.syncAllInventoriesFromMenus();
    }

    @SubscribeEvent
    public static void addMachineBlocks(BlockEntityTypeAddBlocksEvent event) {
        if (ModBlockEntities.pendingMachineBlockCount() == 0) {
            return;
        }
        event.modify(ModBlockEntities.MACHINE.get(), ModBlockEntities.machineBlocks());
    }

    @SubscribeEvent
    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                Capabilities.Energy.BLOCK,
                ModBlockEntities.MACHINE.get(),
                MachineBlockEntity::getEnergyHandler);
        event.registerBlockEntity(
                Capabilities.Item.BLOCK,
                ModBlockEntities.MACHINE.get(),
                MachineBlockEntity::getItemHandler);
        event.registerBlockEntity(
                Capabilities.Fluid.BLOCK,
                ModBlockEntities.MACHINE.get(),
                MachineBlockEntity::getFluidHandler);
    }
}
