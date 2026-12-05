package io.github.imazere.slimefun.bridge.machine;

import java.util.Objects;
import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

import org.jspecify.annotations.Nullable;

import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.registry.ModBlockEntities;

/**
 * Placeable Slimefun machine block that hosts a {@link MachineBlockEntity}.
 */
public class MachineBlock extends BaseEntityBlock {
    private final SlimefunItemId slimefunId;
    private final Supplier<BlockEntityType<MachineBlockEntity>> type;

    public MachineBlock(
            BlockBehaviour.Properties properties,
            SlimefunItemId slimefunId,
            Supplier<BlockEntityType<MachineBlockEntity>> type) {
        super(properties);
        this.slimefunId = Objects.requireNonNull(slimefunId, "slimefunId");
        this.type = Objects.requireNonNull(type, "type");
    }

    public MachineBlock(BlockBehaviour.Properties properties, SlimefunItemId slimefunId) {
        this(properties, slimefunId, ModBlockEntities.MACHINE);
    }

    public SlimefunItemId slimefunId() {
        return slimefunId;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MachineBlockEntity(type.get(), pos, state, slimefunId);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(
            Level level, BlockState state, BlockEntityType<T> blockEntityType) {
        // Logical ticking goes through MachineTickScheduler on the server tick bus.
        return null;
    }
}
