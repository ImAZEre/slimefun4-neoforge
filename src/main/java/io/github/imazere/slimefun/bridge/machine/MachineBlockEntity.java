package io.github.imazere.slimefun.bridge.machine;

import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import org.jspecify.annotations.Nullable;

import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.catalog.gameplay.AndroidScriptLogic;
import io.github.imazere.slimefun.api.catalog.gameplay.FurnaceCookState;
import io.github.imazere.slimefun.api.fluid.FluidStack;
import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.inventory.BlockMenuPreset;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.machine.MachineDefinition;
import io.github.imazere.slimefun.api.machine.MachineLocation;
import io.github.imazere.slimefun.api.machine.PlacedMachine;
import io.github.imazere.slimefun.api.machine.PlacementExtras;
import io.github.imazere.slimefun.api.machine.WorldMachineTracker;
import io.github.imazere.slimefun.api.tick.TickingMachine;
import io.github.imazere.slimefun.bridge.android.AndroidGameEvents;
import io.github.imazere.slimefun.bridge.inventory.MachineChestMenu;
import io.github.imazere.slimefun.bridge.inventory.MachineFurnaceMenu;
import io.github.imazere.slimefun.bridge.inventory.MachineInventory;
import io.github.imazere.slimefun.bridge.inventory.RoleAwareItemHandler;
import io.github.imazere.slimefun.bridge.world.LevelWorldEnvironmentView;
import io.github.imazere.slimefun.registry.ModBlockEntities;

/**
 * Block entity that attaches a {@link MachineDefinition} into the world tracker, hosts an optional
 * {@link BlockMenu} inventory, and exposes FE / item capabilities.
 */
public class MachineBlockEntity extends BlockEntity implements MenuProvider {
    private static final String TAG_ITEM_ID = "slimefun_id";
    private static final String TAG_ENERGY_ID = "energy_id";
    private static final String TAG_STORED = "energy_stored";
    private static final String TAG_INVENTORY = "inventory";
    /** Live server BEs — used to push logical menu charge/items after machine ticks. */
    private static final Set<MachineBlockEntity> LIVE = ConcurrentHashMap.newKeySet();
    private static final String TAG_FLUID_ID = "fluid_tank_id";
    private static final String TAG_FLUID_TYPE = "fluid_type";
    private static final String TAG_FLUID_AMOUNT = "fluid_amount";
    private static final String TAG_STORAGE_ID = "storage_id";
    private static final String TAG_WIRELESS_ID = "wireless_id";
    private static final String TAG_WIRELESS_CHANNEL = "wireless_channel";

    private SlimefunItemId slimefunId;
    private @Nullable UUID persistedEnergyId;
    private long persistedStored;
    private PlacementExtras persistedExtras = PlacementExtras.EMPTY;
    private boolean attached;
    private @Nullable PlacedMachine placed;
    private @Nullable MachineInventory inventory;
    private boolean inventoryLoaded;
    private ValueInput.@Nullable TypedInputList<ItemStack> pendingInventory;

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

    public Optional<MachineInventory> inventory() {
        return Optional.ofNullable(inventory);
    }

    public Optional<BlockMenu> menu() {
        return inventory == null ? Optional.empty() : Optional.of(inventory.menu());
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

    public @Nullable ResourceHandler<ItemResource> getItemHandler(@Nullable Direction side) {
        return inventory == null ? null : new RoleAwareItemHandler(inventory);
    }

    public @Nullable ResourceHandler<FluidResource> getFluidHandler(@Nullable Direction side) {
        if (placed == null) {
            return null;
        }
        return placed.fluidTankId()
                .flatMap(id -> Slimefun.getInstance().fluidCapBridge().getHandler(id))
                .orElse(null);
    }

    public MachineLocation machineLocation() {
        Level level = Objects.requireNonNull(getLevel(), "level");
        String dimension = level.dimension().identifier().toString();
        BlockPos pos = getBlockPos();
        return MachineLocation.of(dimension, pos.getX(), pos.getY(), pos.getZ());
    }

    /**
     * Ensures this BE is registered with the world machine tracker and menu registry.
     */
    public void ensureAttached() {
        Level level = getLevel();
        if (level == null || level.isClientSide() || attached) {
            ensureInventory();
            return;
        }

        MachineLocation location = machineLocation();
        WorldMachineTracker tracker = Slimefun.api().worldMachines();
        Optional<PlacedMachine> existing = tracker.get(location);
        if (existing.isPresent()) {
            placed = existing.get();
        } else {
            Optional<MachineDefinition> definition =
                    Slimefun.api().machineDefinitions().get(slimefunId);
            if (definition.isEmpty()) {
                Slimefun.LOGGER.warn("No machine definition for placed block {}", slimefunId);
            } else {
                LevelWorldEnvironmentView env = new LevelWorldEnvironmentView(level);
                placed = tracker.place(
                        definition.get(),
                        location,
                        persistedEnergyId,
                        persistedStored,
                        env,
                        persistedExtras);
                placed.energyId()
                        .ifPresent(id -> Slimefun.getInstance().energyFeBridge().wrapExisting(id));
                placed.fluidTankId()
                        .ifPresent(id ->
                                Slimefun.getInstance().fluidCapBridge().wrapExisting(id));
            }
        }
        attached = true;
        LIVE.add(this);
        ensureInventory();
        wireWorldBehaviors(level);
    }

    private void wireWorldBehaviors(Level level) {
        if (!(level instanceof ServerLevel serverLevel) || placed == null) {
            return;
        }
        placed.logic().ifPresent(logic -> {
            if (logic instanceof AndroidScriptLogic android) {
                android.setWorldActor(AndroidGameEvents.levelActor(serverLevel));
            }
            if (logic instanceof io.github.imazere.slimefun.api.catalog.gameplay.IndustrialMinerLogic miner) {
                miner.setWorldActor(AndroidGameEvents.levelActor(serverLevel));
            }
            if (logic instanceof io.github.imazere.slimefun.api.catalog.gameplay.HologramProjectorLogic hologram) {
                io.github.imazere.slimefun.bridge.gadget.HologramGameEvents.syncWorldDisplay(
                        serverLevel, getBlockPos(), hologram);
            }
        });
        placed.wireless().ifPresent(endpoint -> {
            String key = locationKey(placed.location());
            Slimefun.api()
                    .namedStorage()
                    .loadCargoFrequency(key)
                    .ifPresent(endpoint::setFrequency);
        });
    }

    private static String locationKey(io.github.imazere.slimefun.api.machine.MachineLocation loc) {
        return loc.dimension().orElse("minecraft:overworld")
                + "@"
                + loc.x().orElse(0)
                + ","
                + loc.y().orElse(0)
                + ","
                + loc.z().orElse(0);
    }

    private void clearWorldBehaviors(Level level) {
        if (!(level instanceof ServerLevel serverLevel) || placed == null) {
            return;
        }
        placed.logic().ifPresent(logic -> {
            if (logic instanceof io.github.imazere.slimefun.api.catalog.gameplay.HologramProjectorLogic hologram) {
                io.github.imazere.slimefun.bridge.gadget.HologramGameEvents.removeWorldDisplay(
                        serverLevel, hologram);
            }
        });
    }

    /**
     * Pushes logical {@link BlockMenu} state (including item charge) into open Minecraft containers
     * so charging-bench / machine ticks are visible without reopening the GUI.
     */
    public static void syncAllInventoriesFromMenus() {
        for (MachineBlockEntity be : LIVE) {
            if (be.inventory != null && be.hasLevel() && !be.getLevel().isClientSide()) {
                be.inventory.pushToContainer();
                be.setChanged();
            }
        }
    }

    private void ensureInventory() {
        Level level = getLevel();
        if (level == null || level.isClientSide() || inventory != null) {
            return;
        }
        Optional<BlockMenuPreset> preset = Slimefun.api().menus().getPreset(slimefunId);
        if (preset.isEmpty()) {
            return;
        }
        MachineLocation location = machineLocation();
        BlockMenu menu = Slimefun.api().menus().create(location, slimefunId);
        inventory = new MachineInventory(menu);
        inventoryLoaded = true;
        applyPendingInventory();
        setChanged();
    }

    public void detach() {
        LIVE.remove(this);
        if (!attached && inventory == null) {
            return;
        }
        Level level = getLevel();
        if (level != null) {
            clearWorldBehaviors(level);
        }
        snapshotEnergy();
        dropInventory();
        removeFromTrackers();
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
        persistedExtras = placed.snapshotExtras();
        placed.fluidTankId()
                .ifPresent(id -> Slimefun.getInstance().fluidCapBridge().invalidate(id));
    }

    private void dropInventory() {
        Level level = getLevel();
        if (level == null || inventory == null) {
            return;
        }
        inventory.pullFromContainer();
        Containers.dropContents(level, getBlockPos(), inventory.container());
    }

    private void removeFromTrackers() {
        Level level = getLevel();
        if (level != null) {
            MachineLocation location = machineLocation();
            Slimefun.api().worldMachines().remove(location);
            Slimefun.api().menus().remove(location);
        }
        placed = null;
        inventory = null;
        inventoryLoaded = false;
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
        if (level != null && !level.isClientSide() && (attached || inventory != null)) {
            clearWorldBehaviors(level);
            snapshotEnergy();
            // Chunk unload: keep items in BE NBT; do not drop.
            if (inventory != null) {
                inventory.pullFromContainer();
                Slimefun.api().menus().remove(machineLocation());
                inventory = null;
                inventoryLoaded = false;
            }
            Slimefun.api().worldMachines().remove(machineLocation());
            placed = null;
            attached = false;
        }
        super.setRemoved();
    }

    @Override
    public Component getDisplayName() {
        if (inventory != null) {
            String title = inventory.preset().title();
            // Minimal furnace polish: surface that cook progress is SMELTERY-backed, not vanilla book.
            if (furnaceCookState().isPresent()) {
                return Component.literal(title + " §8(SMELTERY)");
            }
            return Component.literal(title);
        }
        return Component.literal(slimefunId.path());
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        if (inventory == null) {
            return null;
        }
        Optional<FurnaceCookState> cook = furnaceCookState();
        if (cook.isPresent()) {
            return new MachineFurnaceMenu(
                    containerId, playerInventory, inventory, () -> furnaceCookState().orElse(null));
        }
        int rows = inventory.preset().rows();
        MenuType<ChestMenu> type = switch (rows) {
            case 1 -> MenuType.GENERIC_9x1;
            case 2 -> MenuType.GENERIC_9x2;
            case 3 -> MenuType.GENERIC_9x3;
            case 4 -> MenuType.GENERIC_9x4;
            case 5 -> MenuType.GENERIC_9x5;
            case 6 -> MenuType.GENERIC_9x6;
            default -> MenuType.GENERIC_9x3;
        };
        return new MachineChestMenu(type, containerId, playerInventory, inventory, rows);
    }

    public boolean hasMenu() {
        return inventory != null;
    }

    /**
     * AbstractFurnace-shaped cook/burn progress when this BE hosts an enhanced furnace ticker.
     */
    public Optional<FurnaceCookState> furnaceCookState() {
        if (placed == null) {
            return Optional.empty();
        }
        Optional<TickingMachine> logic = placed.logic();
        if (logic.isPresent() && logic.get() instanceof FurnaceCookState cook) {
            return Optional.of(cook);
        }
        return Optional.empty();
    }

    public int litTimeRemaining() {
        return furnaceCookState().map(FurnaceCookState::litTimeRemaining).orElse(0);
    }

    public int litTotalTime() {
        return furnaceCookState().map(FurnaceCookState::litTotalTime).orElse(0);
    }

    public int cookingTimer() {
        return furnaceCookState().map(FurnaceCookState::cookingTimer).orElse(0);
    }

    public int cookingTotalTime() {
        return furnaceCookState().map(FurnaceCookState::cookingTotalTime).orElse(0);
    }

    public boolean isFurnaceLit() {
        return furnaceCookState().map(FurnaceCookState::isLit).orElse(false);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putString(TAG_ITEM_ID, slimefunId.toString());
        PlacementExtras extras = placed != null ? placed.snapshotExtras() : persistedExtras;
        if (placed != null) {
            placed.energyId().ifPresent(id -> output.putString(TAG_ENERGY_ID, id.toString()));
            placed.energy().ifPresent(node -> output.putLong(TAG_STORED, node.stored()));
        } else {
            if (persistedEnergyId != null) {
                output.putString(TAG_ENERGY_ID, persistedEnergyId.toString());
            }
            output.putLong(TAG_STORED, persistedStored);
        }
        extras.fluidTankId().ifPresent(id -> output.putString(TAG_FLUID_ID, id.toString()));
        extras.fluidId().ifPresent(id -> output.putString(TAG_FLUID_TYPE, id));
        if (extras.fluidStoredMb() > 0) {
            output.putLong(TAG_FLUID_AMOUNT, extras.fluidStoredMb());
        }
        extras.storageId().ifPresent(id -> output.putString(TAG_STORAGE_ID, id.toString()));
        extras.wirelessId().ifPresent(id -> output.putString(TAG_WIRELESS_ID, id.toString()));
        extras.wirelessChannelId()
                .ifPresent(id -> output.putString(TAG_WIRELESS_CHANNEL, id.toString()));
        if (inventory != null) {
            inventory.saveItems(output, TAG_INVENTORY);
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        input.getString(TAG_ITEM_ID).ifPresent(raw -> slimefunId = SlimefunItemId.parse(raw));
        persistedEnergyId = input.getString(TAG_ENERGY_ID).map(UUID::fromString).orElse(null);
        persistedStored = input.getLongOr(TAG_STORED, 0L);
        UUID fluidId = input.getString(TAG_FLUID_ID).map(UUID::fromString).orElse(null);
        String fluidType = input.getString(TAG_FLUID_TYPE).orElse(null);
        long fluidAmount = input.getLongOr(TAG_FLUID_AMOUNT, 0L);
        UUID storageId = input.getString(TAG_STORAGE_ID).map(UUID::fromString).orElse(null);
        UUID wirelessId = input.getString(TAG_WIRELESS_ID).map(UUID::fromString).orElse(null);
        UUID wirelessChannel =
                input.getString(TAG_WIRELESS_CHANNEL).map(UUID::fromString).orElse(null);
        FluidStack fluidContent =
                fluidType == null || fluidAmount <= 0
                        ? FluidStack.EMPTY
                        : FluidStack.of(fluidType, fluidAmount);
        PlacementExtras extras = PlacementExtras.EMPTY;
        if (fluidId != null) {
            extras = extras.withFluid(fluidId, fluidContent);
        }
        if (storageId != null) {
            extras = extras.withStorage(storageId);
        }
        if (wirelessId != null) {
            extras = extras.withWireless(wirelessId, wirelessChannel);
        }
        persistedExtras = extras;
        // Inventory contents applied after ensureInventory creates the container.
        pendingInventory = input.list(TAG_INVENTORY, ItemStack.CODEC).orElse(null);
    }


    private void applyPendingInventory() {
        if (inventory == null || pendingInventory == null) {
            return;
        }
        inventory.loadItems(pendingInventory);
        pendingInventory = null;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    /**
     * Called after inventory creation to restore saved stacks.
     */
    public void finishInventoryLoad() {
        if (!inventoryLoaded) {
            ensureInventory();
        }
        applyPendingInventory();
    }
}
