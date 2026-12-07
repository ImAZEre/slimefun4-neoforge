package io.github.imazere.slimefun.bridge.android;

import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.android.AndroidInstruction;
import io.github.imazere.slimefun.api.android.AndroidScriptEditor;
import io.github.imazere.slimefun.api.android.AndroidWorldActor;
import io.github.imazere.slimefun.api.catalog.gameplay.AndroidScriptLogic;
import io.github.imazere.slimefun.api.machine.MachineLocation;
import io.github.imazere.slimefun.api.machine.PlacedMachine;
import io.github.imazere.slimefun.api.tick.TickingMachine;
import io.github.imazere.slimefun.bridge.machine.MachineBlockEntity;

/**
 * Android world dig/move/farm actor wiring + shift-right-click script editor UI.
 */
@EventBusSubscriber(modid = Slimefun.MOD_ID)
public final class AndroidGameEvents {
    private AndroidGameEvents() {}

    @SubscribeEvent
    public static void onRightClick(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!player.isShiftKeyDown()) {
            return;
        }
        Level level = event.getLevel();
        if (level.isClientSide()) {
            return;
        }
        BlockEntity be = level.getBlockEntity(event.getPos());
        if (!(be instanceof MachineBlockEntity machine)) {
            return;
        }
        machine.ensureAttached();
        Optional<PlacedMachine> placed = machine.placed();
        if (placed.isEmpty()) {
            return;
        }
        Optional<TickingMachine> logic = placed.get().logic();
        if (logic.isEmpty() || !(logic.get() instanceof AndroidScriptLogic android)) {
            return;
        }
        android.setWorldActor(levelActor((ServerLevel) level));
        openScriptEditor(player, machine, android);
        event.setCanceled(true);
    }

    public static AndroidWorldActor levelActor(ServerLevel level) {
        return new AndroidWorldActor() {
            @Override
            public boolean dig(Pos pos) {
                BlockPos blockPos = new BlockPos(pos.x(), pos.y(), pos.z());
                BlockState state = level.getBlockState(blockPos);
                if (state.isAir() || state.getDestroySpeed(level, blockPos) < 0) {
                    return false;
                }
                return level.destroyBlock(blockPos, true);
            }

            @Override
            public boolean move(Pos from, Pos to) {
                BlockPos source = new BlockPos(from.x(), from.y(), from.z());
                BlockPos dest = new BlockPos(to.x(), to.y(), to.z());
                if (!level.getBlockState(dest).isAir()) {
                    return false;
                }
                BlockEntity be = level.getBlockEntity(source);
                if (!(be instanceof MachineBlockEntity machine)) {
                    return level.getBlockState(dest).isAir();
                }
                BlockState state = level.getBlockState(source);
                // Snapshot + clear source, then place identical machine at destination.
                machine.ensureAttached();
                var placedOpt = machine.placed();
                long stored = placedOpt.flatMap(p -> p.energy().map(n -> n.stored())).orElse(0L);
                machine.detach();
                level.removeBlock(source, false);
                level.setBlock(dest, state, Block.UPDATE_ALL);
                BlockEntity destBe = level.getBlockEntity(dest);
                if (destBe instanceof MachineBlockEntity destMachine) {
                    // Persist energy id onto the new BE via place path.
                    destMachine.ensureAttached();
                    destMachine
                            .placed()
                            .flatMap(p -> p.energy())
                            .ifPresent(node -> {
                                if (stored > 0) {
                                    node.setStored(Math.min(node.capacity(), stored));
                                }
                            });
                    return true;
                }
                // Fallback: restore source if dest failed.
                level.setBlock(source, state, Block.UPDATE_ALL);
                return false;
            }

            @Override
            public boolean farm(Pos pos) {
                BlockPos blockPos = new BlockPos(pos.x(), pos.y(), pos.z());
                BlockState state = level.getBlockState(blockPos);
                if (state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state)) {
                    level.destroyBlock(blockPos, true);
                    level.setBlock(blockPos, crop.getStateForAge(0), Block.UPDATE_ALL);
                    return true;
                }
                return false;
            }

            @Override
            public boolean attack(Pos origin, String filter) {
                BlockPos center = new BlockPos(origin.x(), origin.y(), origin.z());
                var box = new net.minecraft.world.phys.AABB(center).inflate(1.5d);
                for (var entity : level.getEntitiesOfClass(
                        net.minecraft.world.entity.LivingEntity.class, box)) {
                    if (entity instanceof Player) {
                        continue;
                    }
                    boolean animal = entity instanceof net.minecraft.world.entity.animal.Animal;
                    boolean adultAnimal = animal
                            && entity instanceof net.minecraft.world.entity.AgeableMob ageable
                            && !ageable.isBaby();
                    boolean mob = entity instanceof net.minecraft.world.entity.monster.Enemy;
                    boolean match = switch (filter) {
                        case "MOBS" -> mob;
                        case "ANIMALS" -> animal;
                        case "ANIMALS_ADULT" -> adultAnimal;
                        default -> mob || animal;
                    };
                    if (match) {
                        entity.hurtServer(level, level.damageSources().generic(), 4.0f);
                        return true;
                    }
                }
                return false;
            }

            @Override
            public boolean fish(Pos pos) {
                BlockPos blockPos = new BlockPos(pos.x(), pos.y(), pos.z());
                BlockState state = level.getBlockState(blockPos);
                if (!state.getFluidState().isSource()
                        && !level.getBlockState(blockPos.below()).getFluidState().isSource()) {
                    return false;
                }
                ItemStack fish = new ItemStack(Items.COD);
                net.minecraft.world.entity.item.ItemEntity drop =
                        new net.minecraft.world.entity.item.ItemEntity(
                                level,
                                blockPos.getX() + 0.5,
                                blockPos.getY() + 1.0,
                                blockPos.getZ() + 0.5,
                                fish);
                return level.addFreshEntity(drop);
            }

            @Override
            public boolean chop(Pos pos) {
                BlockPos blockPos = new BlockPos(pos.x(), pos.y(), pos.z());
                BlockState state = level.getBlockState(blockPos);
                if (!state.is(net.minecraft.tags.BlockTags.LOGS)
                        && !state.is(net.minecraft.tags.BlockTags.LEAVES)) {
                    return false;
                }
                return level.destroyBlock(blockPos, true);
            }
        };
    }

    private static void openScriptEditor(
            ServerPlayer player, MachineBlockEntity machine, AndroidScriptLogic android) {
        AndroidScriptEditor editor = new AndroidScriptEditor(android.script());
        SimpleContainer container = new SimpleContainer(9);
        refreshEditorItems(container, editor, android);

        player.openMenu(new SimpleMenuProvider(
                (id, inv, p) -> new ChestMenu(MenuType.GENERIC_9x1, id, inv, container, 1) {
                    @Override
                    public void clicked(int slotId, int button, ContainerInput input, Player clicker) {
                        if (slotId >= 0 && slotId < 9) {
                            handleEditorClick(slotId, editor, android, machine, container);
                            return;
                        }
                        super.clicked(slotId, button, input, clicker);
                    }
                },
                Component.literal("Android Script Editor")));
    }

    private static void handleEditorClick(
            int slot,
            AndroidScriptEditor editor,
            AndroidScriptLogic android,
            MachineBlockEntity machine,
            SimpleContainer container) {
        switch (slot) {
            case 0 -> editor.append(AndroidInstruction.TURN_LEFT);
            case 1 -> editor.append(AndroidInstruction.GO_FORWARD);
            case 2 -> editor.append(AndroidInstruction.DIG_FORWARD);
            case 3 -> editor.append(AndroidInstruction.FARM_FORWARD);
            case 4 -> editor.popLast();
            case 5 -> android.setPaused(!android.paused());
            case 8 -> {
                android.applyEditor(editor);
                MachineLocation loc = machine.machineLocation();
                String key = loc.dimension().orElse("minecraft:overworld")
                        + "@"
                        + loc.x().orElse(0)
                        + ","
                        + loc.y().orElse(0)
                        + ","
                        + loc.z().orElse(0);
                Slimefun.api().namedStorage().saveAndroidScript(key, android.script().source());
            }
            default -> {}
        }
        refreshEditorItems(container, editor, android);
    }

    private static void refreshEditorItems(
            SimpleContainer container, AndroidScriptEditor editor, AndroidScriptLogic android) {
        container.setItem(0, labeled(Items.DYE.pick(DyeColor.LIME), "Append TURN_LEFT"));
        container.setItem(1, labeled(Items.DYE.pick(DyeColor.ORANGE), "Append GO_FORWARD"));
        container.setItem(2, labeled(Items.IRON_PICKAXE, "Append DIG_FORWARD"));
        container.setItem(3, labeled(Items.WHEAT, "Append FARM_FORWARD"));
        container.setItem(4, labeled(Items.BARRIER, "Pop last"));
        container.setItem(5, labeled(Items.REDSTONE_TORCH, android.paused() ? "Resume" : "Pause"));
        container.setItem(8, labeled(Items.WRITABLE_BOOK, "Save: " + editor.source()));
    }

    private static ItemStack labeled(Item item, String name) {
        ItemStack stack = new ItemStack(item);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return stack;
    }
}
