package io.github.imazere.slimefun.registry;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.bridge.machine.MachineBlockEntity;

/**
 * Block entity types for the core {@code slimefun} namespace.
 *
 * <p>Machine blocks bound through {@link io.github.imazere.slimefun.bridge.item.MinecraftItemBridge}
 * are collected and injected into the shared {@code machine} type via
 * {@link net.neoforged.neoforge.event.BlockEntityTypeAddBlocksEvent}.
 */
public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Slimefun.MOD_ID);

    private static final List<Supplier<? extends Block>> MACHINE_BLOCKS = new ArrayList<>();

    /**
     * Starts with an empty valid-block set; machine blocks are added in
     * {@link io.github.imazere.slimefun.bridge.machine.MachineGameEvents}.
     */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MachineBlockEntity>> MACHINE =
            BLOCK_ENTITY_TYPES.register(
                    "machine",
                    () -> new BlockEntityType<>(MachineBlockEntity::new, Set.of()));

    private ModBlockEntities() {}

    /**
     * Records a block that may host {@link MachineBlockEntity}. Must be called during mod
     * construction before registry events fire.
     */
    public static synchronized void addMachineBlock(Supplier<? extends Block> block) {
        MACHINE_BLOCKS.add(block);
    }

    public static synchronized Block[] machineBlocks() {
        return MACHINE_BLOCKS.stream().map(Supplier::get).toArray(Block[]::new);
    }

    public static synchronized int pendingMachineBlockCount() {
        return MACHINE_BLOCKS.size();
    }
}
