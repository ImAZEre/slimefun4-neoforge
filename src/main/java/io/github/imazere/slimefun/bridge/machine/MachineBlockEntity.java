package io.github.imazere.slimefun.bridge.machine;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import org.jspecify.annotations.Nullable;

import net.neoforged.neoforge.transfer.energy.EnergyHandler;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.machine.MachineDefinition;
import io.github.imazere.slimefun.api.machine.MachineLocation;
import io.github.imazere.slimefun.api.machine.PlacedMachine;
import io.github.imazere.slimefun.api.machine.WorldMachineTracker;
import io.github.imazere.slimefun.registry.ModBlockEntities;

/**
 * Block entity that attaches a {@link MachineDefinition} instance into the world machine tracker
 * and exposes FE via the energy FE bridge.
 */
public class MachineBlockEntity extends BlockEntity {
    private static final String TAG_ITEM_ID = "slimefun_id";
    private static final String TAG_ENERGY_ID = "energy_id";
    private static final String TAG_STORED = "energy_stored";

    private SlimefunItemId slimefunId;
    private @Nullable UUID persistedEnergyId;
    private long persistedStored;
    private boolean attached;
    private @Nullable PlacedMachine placed;

    public MachineBlockEntity(BlockPos pos, BlockState state) {
        this(ModBlockEntities.MACHINE.get(), pos, state, resolveIdFromBlock(state));
    }

    public MachineBlockEntity(
            BlockEntityType<?> type, BlockPos pos, BlockState state, SlimefunItemId slimefunId) {
        super(type, pos, state);
        this.slimefunId = Objects.requireNonNull(slimefunId, "slimefunId");
    }

    private static SlimefunItemId resolveIdFromBlock(BlockState state) {
        if (state.getBlock() instanceof MachineBlock machineBlock) {
            return machineBlock.slimefunId();
        }
        Identifier key = state.getBlock().builtInRegistryHolder().key().identifier();
        return new SlimefunItemId(key.getNamespace(), key.getPath());
    }

    public SlimefunItemId slimefunId() {
        return slimefunId;
    }

    public Optional<PlacedMachine> placed() {
        return Optional.ofNullable(placed);
    }

    public boolean isAttached() {
        return attached;
    }

    public @Nullable EnergyHandler getEnergyHandler(@Nullable Direction side) {
        if (placed == null) {
            return null;
        }
        return placed.energyId()
                .flatMap(id -> Slimefun.getInstance().energyFeBridge().getHandler(id))
                .orElse(null);
    }

    public MachineLocation machineLocation() {
        Level level = Objects.requireNonNull(getLevel(), "level");
        String dimension = level.dimension().identifier().toString();
        BlockPos pos = getBlockPos();
        return MachineLocation.of(dimension, pos.getX(), pos.getY(), pos.getZ());
    }

    /**
     * Ensures this BE is registered with the world machine tracker (place or chunk load).
     */
    public void ensureAttached() {
        Level level = getLevel();
        if (level == null || level.isClientSide() || attached) {
            return;
        }

        MachineLocation location = machineLocation();
        WorldMachineTracker tracker = Slimefun.api().worldMachines();
        Optional<PlacedMachine> existing = tracker.get(location);
        if (existing.isPresent()) {
            placed = existing.get();
            attached = true;
            return;
        }

        Optional<MachineDefinition> definition = Slimefun.api().machineDefinitions().get(slimefunId);
        if (definition.isEmpty()) {
            Slimefun.LOGGER.warn("No machine definition for placed block {}", slimefunId);
            attached = true;
            return;
        }

        placed = tracker.place(definition.get(), location, persistedEnergyId, persistedStored);
        placed.energyId().ifPresent(id -> Slimefun.getInstance().energyFeBridge().wrapExisting(id));
        attached = true;
    }

    public void detach() {
        if (!attached) {
            return;
        }
        snapshotEnergy();
        removeFromTracker();
        attached = false;
    }

    private void snapshotEnergy() {
        if (placed == null) {
            return;
        }
        placed.energy().ifPresent(node -> persistedStored = node.stored());
        placed.energyId().ifPresent(id -> {
            persistedEnergyId = id;
            Slimefun.getInstance().energyFeBridge().invalidate(id);
        });
    }

    private void removeFromTracker() {
        Level level = getLevel();
        if (level != null) {
            Slimefun.api().worldMachines().remove(machineLocation());
        }
        placed = null;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        ensureAttached();
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        detach();
        super.preRemoveSideEffects(pos, state);
    }

    @Override
    public void setRemoved() {
        Level level = getLevel();
        if (level != null && !level.isClientSide() && attached) {
            snapshotEnergy();
            removeFromTracker();
            attached = false;
        }
        super.setRemoved();
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putString(TAG_ITEM_ID, slimefunId.toString());
        if (placed != null) {
            placed.energyId().ifPresent(id -> output.putString(TAG_ENERGY_ID, id.toString()));
            placed.energy().ifPresent(node -> output.putLong(TAG_STORED, node.stored()));
        } else {
            if (persistedEnergyId != null) {
                output.putString(TAG_ENERGY_ID, persistedEnergyId.toString());
            }
            output.putLong(TAG_STORED, persistedStored);
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        input.getString(TAG_ITEM_ID).ifPresent(raw -> slimefunId = SlimefunItemId.parse(raw));
        persistedEnergyId = input.getString(TAG_ENERGY_ID).map(UUID::fromString).orElse(null);
        persistedStored = input.getLongOr(TAG_STORED, 0L);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }
}
