package io.github.imazere.slimefun.bridge.android;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.android.AndroidInstruction;
import io.github.imazere.slimefun.api.android.AndroidScriptEditor;
import io.github.imazere.slimefun.api.android.AndroidWorldActor;
import io.github.imazere.slimefun.api.catalog.gameplay.AndroidScriptLogic;
import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.machine.MachineLocation;
import io.github.imazere.slimefun.api.machine.PlacedMachine;
import io.github.imazere.slimefun.api.tick.TickingMachine;
import io.github.imazere.slimefun.bridge.inventory.LogicalItemStackBridge;
import io.github.imazere.slimefun.bridge.machine.MachineBlockEntity;

/**
 * Android world dig/move/farm/attack/fish/chop/interface actor wiring + shift-right-click script
 * editor UI.
 */
@EventBusSubscriber(modid = Slimefun.MOD_ID)
public final class AndroidGameEvents {
    private static final int MAX_CHOP_REACH = 160;

    private AndroidGameEvents() {}

    @SubscribeEvent
    public static void onRightClick(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        ItemStack hand = event.getItemStack();
        if (LogicalItemStackBridge.fromItemStack(hand)
                .slimefunId()
                .filter(id -> "android_memory_core".equals(id.path()))
                .isPresent()) {
            handleMemoryCore(player, event, hand);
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
                if (dest.getY() < level.getMinY() || dest.getY() >= level.getMaxY()) {
                    return false;
                }
                if (!level.getWorldBorder().isWithinBounds(dest)) {
                    return false;
                }
                if (!level.getBlockState(dest).isAir()) {
                    return false;
                }
                BlockEntity be = level.getBlockEntity(source);
                if (!(be instanceof MachineBlockEntity machine)) {
                    return true;
                }
                BlockState state = level.getBlockState(source);
                machine.ensureAttached();
                var placedOpt = machine.placed();
                long stored = placedOpt.flatMap(p -> p.energy().map(n -> n.stored())).orElse(0L);
                Optional<AndroidScriptLogic> srcAndroid = placedOpt
                        .flatMap(PlacedMachine::logic)
                        .filter(AndroidScriptLogic.class::isInstance)
                        .map(AndroidScriptLogic.class::cast);
                String savedScript = srcAndroid.map(a -> a.script().source()).orElse(null);
                boolean wasPaused = srcAndroid.map(AndroidScriptLogic::paused).orElse(false);
                int fuelLeft = srcAndroid.map(AndroidScriptLogic::fuel).orElse(0);
                int savedIndex = srcAndroid.map(AndroidScriptLogic::index).orElse(0);
                AndroidScriptLogic.Facing savedFacing =
                        srcAndroid.map(AndroidScriptLogic::facing).orElse(AndroidScriptLogic.Facing.NORTH);
                if (savedScript != null) {
                    MachineLocation srcLoc = machine.machineLocation();
                    String key = srcLoc.dimension().orElse("minecraft:overworld")
                            + "@"
                            + dest.getX()
                            + ","
                            + dest.getY()
                            + ","
                            + dest.getZ();
                    // Persist script under destination key so the new BE loads it on attach.
                    Slimefun.api().namedStorage().saveAndroidScript(key, savedScript);
                }
                machine.detach();
                level.removeBlock(source, false);
                level.setBlock(dest, state, Block.UPDATE_ALL);
                BlockEntity destBe = level.getBlockEntity(dest);
                if (destBe instanceof MachineBlockEntity destMachine) {
                    destMachine.ensureAttached();
                    destMachine
                            .placed()
                            .ifPresent(p -> {
                                p.energy()
                                        .ifPresent(node -> {
                                            if (stored > 0) {
                                                node.setStored(Math.min(node.capacity(), stored));
                                            }
                                        });
                                p.logic()
                                        .filter(AndroidScriptLogic.class::isInstance)
                                        .map(AndroidScriptLogic.class::cast)
                                        .ifPresent(android -> {
                                            android.setWorldActor(levelActor(level));
                                            android.setWorldPos(dest.getX(), dest.getY(), dest.getZ());
                                            android.setPaused(wasPaused);
                                            android.setFuel(fuelLeft);
                                            android.setFacing(savedFacing);
                                            android.setIndex(savedIndex);
                                        });
                            });
                    return true;
                }
                level.setBlock(source, state, Block.UPDATE_ALL);
                return false;
            }

            @Override
            public boolean farm(Pos pos) {
                return farm(pos, false);
            }

            @Override
            public boolean farm(Pos pos, boolean exotic) {
                BlockPos blockPos = new BlockPos(pos.x(), pos.y(), pos.z());
                BlockState state = level.getBlockState(blockPos);
                if (state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state)) {
                    level.destroyBlock(blockPos, true);
                    level.setBlock(blockPos, crop.getStateForAge(0), Block.UPDATE_ALL);
                    return true;
                }
                if (exotic
                        && state.is(Blocks.SWEET_BERRY_BUSH)
                        && state.getValue(SweetBerryBushBlock.AGE) >= 3) {
                    level.destroyBlock(blockPos, true);
                    level.setBlock(
                            blockPos,
                            Blocks.SWEET_BERRY_BUSH
                                    .defaultBlockState()
                                    .setValue(SweetBerryBushBlock.AGE, 0),
                            Block.UPDATE_ALL);
                    return true;
                }
                return false;
            }

            @Override
            public boolean attack(
                    Pos origin, int facingDx, int facingDz, String filter, float damage, double radius) {
                BlockPos center = new BlockPos(origin.x(), origin.y(), origin.z());
                AABB box = new AABB(center).inflate(radius);
                for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, box)) {
                    if (entity instanceof Player) {
                        continue;
                    }
                    if (!isFacingEntity(origin, facingDx, facingDz, entity)) {
                        continue;
                    }
                    boolean animal = entity instanceof Animal;
                    boolean adultAnimal =
                            animal && entity instanceof AgeableMob ageable && !ageable.isBaby();
                    boolean mob = entity instanceof Enemy;
                    boolean match = switch (filter) {
                        case "MOBS" -> mob;
                        case "ANIMALS" -> animal;
                        case "ANIMALS_ADULT" -> adultAnimal;
                        default -> mob || animal;
                    };
                    if (match) {
                        entity.hurtServer(level, level.damageSources().generic(), damage);
                        return true;
                    }
                }
                return false;
            }

            @Override
            public boolean fish(
                    Pos pos, int tier, java.util.function.Consumer<LogicalItemStack> lootSink) {
                BlockPos blockPos = new BlockPos(pos.x(), pos.y(), pos.z());
                BlockPos water = blockPos.below();
                if (!level.getBlockState(water).getFluidState().isSource()
                        && !level.getBlockState(blockPos).getFluidState().isSource()) {
                    return false;
                }
                int chance = Math.max(1, 10 * tier);
                if (ThreadLocalRandom.current().nextInt(100) >= chance) {
                    return false;
                }
                LogicalItemStack loot = rollFishLoot();
                lootSink.accept(loot);
                ItemStack stack = toVanillaStack(loot);
                if (!stack.isEmpty()) {
                    level.addFreshEntity(new ItemEntity(
                            level,
                            blockPos.getX() + 0.5,
                            blockPos.getY() + 1.0,
                            blockPos.getZ() + 0.5,
                            stack));
                }
                return true;
            }

            @Override
            public boolean chopTree(Pos androidPos, int facingDx, int facingDz) {
                BlockPos base = new BlockPos(
                        androidPos.x() + facingDx, androidPos.y(), androidPos.z() + facingDz);
                if (!level.getWorldBorder().isWithinBounds(base)) {
                    return true;
                }
                if (!level.getBlockState(base).is(BlockTags.LOGS)) {
                    return true;
                }
                List<BlockPos> vein = collectLogVein(level, base);
                if (vein.isEmpty()) {
                    return true;
                }
                // Highest Y first, then farthest from base — approximate upstream Vein order.
                vein.sort((a, b) -> {
                    int byY = Integer.compare(a.getY(), b.getY());
                    if (byY != 0) {
                        return byY;
                    }
                    return Integer.compare(a.distManhattan(base), b.distManhattan(base));
                });
                BlockPos log = vein.get(vein.size() - 1);
                BlockState logState = level.getBlockState(log);
                boolean bottom = log.getY() == base.getY();
                level.destroyBlock(log, true);
                if (bottom) {
                    placeSapling(level, log, logState);
                }
                return false;
            }

            @Override
            public boolean depositItems(Pos interfacePos) {
                return transferWithInterface(interfacePos, "android_interface_items", true);
            }

            @Override
            public boolean pullFuel(Pos interfacePos) {
                return transferWithInterface(interfacePos, "android_interface_fuel", false);
            }

            private boolean transferWithInterface(
                    Pos interfacePos, String expectedPath, boolean deposit) {
                BlockPos pos = new BlockPos(interfacePos.x(), interfacePos.y(), interfacePos.z());
                BlockEntity be = level.getBlockEntity(pos);
                if (!(be instanceof MachineBlockEntity iface)
                        || !iface.slimefunId().path().equals(expectedPath)) {
                    return false;
                }
                iface.ensureAttached();
                Optional<BlockMenu> ifaceMenu = asMenu(iface);
                for (Direction dir : Direction.values()) {
                    BlockEntity neighbor = level.getBlockEntity(pos.relative(dir));
                    if (!(neighbor instanceof MachineBlockEntity androidBe)) {
                        continue;
                    }
                    androidBe.ensureAttached();
                    Optional<TickingMachine> logic =
                            androidBe.placed().flatMap(PlacedMachine::logic);
                    if (logic.isEmpty() || !(logic.get() instanceof AndroidScriptLogic)) {
                        continue;
                    }
                    Optional<BlockMenu> androidMenu = asMenu(androidBe);
                    if (ifaceMenu.isEmpty() || androidMenu.isEmpty()) {
                        continue;
                    }
                    if (deposit) {
                        pushOutputsToInterface(androidMenu.get(), ifaceMenu.get());
                    } else {
                        pullFuelFromInterface(ifaceMenu.get(), androidMenu.get());
                    }
                    return true;
                }
                return false;
            }
        };
    }

    private static Optional<BlockMenu> asMenu(MachineBlockEntity machine) {
        return Optional.ofNullable(machine.machineLocation())
                .flatMap(loc -> Slimefun.api().menus().get(loc));
    }

    private static void pushOutputsToInterface(BlockMenu androidMenu, BlockMenu ifaceMenu) {
        for (int slot = 0; slot < androidMenu.size(); slot++) {
            var spec = androidMenu.preset().slot(slot);
            if (spec.isEmpty() || !spec.get().allowsExtract()) {
                continue;
            }
            LogicalItemStack stack = androidMenu.get(slot);
            if (stack.isEmpty()) {
                continue;
            }
            int leftover = ifaceMenu.insert(stack);
            if (leftover <= 0) {
                androidMenu.clear(slot);
            } else if (leftover < stack.count()) {
                androidMenu.set(slot, stack.withCount(leftover));
            }
        }
    }

    private static void pullFuelFromInterface(BlockMenu ifaceMenu, BlockMenu androidMenu) {
        LogicalItemStack currentFuel = androidMenu.get(AndroidScriptLogic.FUEL_SLOT);
        for (int slot = 0; slot < ifaceMenu.size(); slot++) {
            var spec = ifaceMenu.preset().slot(slot);
            if (spec.isEmpty() || !spec.get().allowsExtract()) {
                continue;
            }
            LogicalItemStack stack = ifaceMenu.get(slot);
            if (stack.isEmpty()) {
                continue;
            }
            if (currentFuel.isEmpty()) {
                androidMenu.set(AndroidScriptLogic.FUEL_SLOT, stack);
                ifaceMenu.clear(slot);
                return;
            }
            if (currentFuel.sameItem(stack)) {
                int space = 64 - currentFuel.count();
                if (space <= 0) {
                    return;
                }
                int moved = Math.min(space, stack.count());
                androidMenu.set(
                        AndroidScriptLogic.FUEL_SLOT,
                        currentFuel.withCount(currentFuel.count() + moved));
                int left = stack.count() - moved;
                ifaceMenu.set(slot, left <= 0 ? LogicalItemStack.EMPTY : stack.withCount(left));
                return;
            }
        }
    }

    private static boolean isFacingEntity(
            AndroidWorldActor.Pos origin, int facingDx, int facingDz, LivingEntity entity) {
        double ex = entity.getX();
        double ez = entity.getZ();
        if (facingDz < 0) {
            return ez < origin.z();
        }
        if (facingDz > 0) {
            return ez > origin.z();
        }
        if (facingDx > 0) {
            return ex > origin.x();
        }
        if (facingDx < 0) {
            return ex < origin.x();
        }
        return false;
    }

    private static List<BlockPos> collectLogVein(ServerLevel level, BlockPos start) {
        List<BlockPos> found = new ArrayList<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        Set<BlockPos> seen = new HashSet<>();
        queue.add(start);
        while (!queue.isEmpty() && found.size() < MAX_CHOP_REACH) {
            BlockPos pos = queue.removeFirst();
            if (!seen.add(pos)) {
                continue;
            }
            if (!level.getBlockState(pos).is(BlockTags.LOGS)) {
                continue;
            }
            found.add(pos);
            for (int dy = -1; dy <= 1; dy++) {
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0) {
                            continue;
                        }
                        queue.add(pos.offset(dx, dy, dz));
                    }
                }
            }
        }
        return found;
    }

    private static void placeSapling(ServerLevel level, BlockPos log, BlockState logState) {
        Block sapling = Blocks.OAK_SAPLING;
        if (logState.is(Blocks.BIRCH_LOG)
                || logState.is(Blocks.BIRCH_WOOD)
                || logState.is(Blocks.STRIPPED_BIRCH_LOG)
                || logState.is(Blocks.STRIPPED_BIRCH_WOOD)) {
            sapling = Blocks.BIRCH_SAPLING;
        } else if (logState.is(Blocks.SPRUCE_LOG)
                || logState.is(Blocks.SPRUCE_WOOD)
                || logState.is(Blocks.STRIPPED_SPRUCE_LOG)
                || logState.is(Blocks.STRIPPED_SPRUCE_WOOD)) {
            sapling = Blocks.SPRUCE_SAPLING;
        } else if (logState.is(Blocks.JUNGLE_LOG)
                || logState.is(Blocks.JUNGLE_WOOD)
                || logState.is(Blocks.STRIPPED_JUNGLE_LOG)
                || logState.is(Blocks.STRIPPED_JUNGLE_WOOD)) {
            sapling = Blocks.JUNGLE_SAPLING;
        } else if (logState.is(Blocks.ACACIA_LOG)
                || logState.is(Blocks.ACACIA_WOOD)
                || logState.is(Blocks.STRIPPED_ACACIA_LOG)
                || logState.is(Blocks.STRIPPED_ACACIA_WOOD)) {
            sapling = Blocks.ACACIA_SAPLING;
        } else if (logState.is(Blocks.DARK_OAK_LOG)
                || logState.is(Blocks.DARK_OAK_WOOD)
                || logState.is(Blocks.STRIPPED_DARK_OAK_LOG)
                || logState.is(Blocks.STRIPPED_DARK_OAK_WOOD)) {
            sapling = Blocks.DARK_OAK_SAPLING;
        } else if (logState.is(Blocks.CHERRY_LOG)
                || logState.is(Blocks.CHERRY_WOOD)
                || logState.is(Blocks.STRIPPED_CHERRY_LOG)
                || logState.is(Blocks.STRIPPED_CHERRY_WOOD)) {
            sapling = Blocks.CHERRY_SAPLING;
        } else if (logState.is(Blocks.MANGROVE_LOG)
                || logState.is(Blocks.MANGROVE_WOOD)
                || logState.is(Blocks.STRIPPED_MANGROVE_LOG)
                || logState.is(Blocks.STRIPPED_MANGROVE_WOOD)) {
            sapling = Blocks.MANGROVE_PROPAGULE;
        } else if (logState.is(Blocks.CRIMSON_STEM)
                || logState.is(Blocks.CRIMSON_HYPHAE)
                || logState.is(Blocks.STRIPPED_CRIMSON_STEM)
                || logState.is(Blocks.STRIPPED_CRIMSON_HYPHAE)) {
            sapling = Blocks.CRIMSON_FUNGUS;
        } else if (logState.is(Blocks.WARPED_STEM)
                || logState.is(Blocks.WARPED_HYPHAE)
                || logState.is(Blocks.STRIPPED_WARPED_STEM)
                || logState.is(Blocks.STRIPPED_WARPED_HYPHAE)) {
            sapling = Blocks.WARPED_FUNGUS;
        }
        BlockPos soil = log.below();
        BlockState soilState = level.getBlockState(soil);
        if (soilState.is(BlockTags.DIRT)
                || soilState.is(Blocks.NETHERRACK)
                || soilState.is(Blocks.CRIMSON_NYLIUM)
                || soilState.is(Blocks.WARPED_NYLIUM)
                || soilState.is(Blocks.MUD)) {
            level.setBlock(log, sapling.defaultBlockState(), Block.UPDATE_ALL);
        }
    }

    private static LogicalItemStack rollFishLoot() {
        int roll = ThreadLocalRandom.current().nextInt(100);
        if (roll < 25) {
            return LogicalItemStack.ofVanilla("minecraft:cod", 1);
        }
        if (roll < 50) {
            return LogicalItemStack.ofVanilla("minecraft:salmon", 1);
        }
        if (roll < 60) {
            return LogicalItemStack.ofVanilla("minecraft:tropical_fish", 1);
        }
        if (roll < 70) {
            return LogicalItemStack.ofVanilla("minecraft:pufferfish", 1);
        }
        if (roll < 80) {
            return LogicalItemStack.ofVanilla("minecraft:bone", 1);
        }
        if (roll < 88) {
            return LogicalItemStack.ofVanilla("minecraft:string", 1);
        }
        if (roll < 94) {
            return LogicalItemStack.ofVanilla("minecraft:ink_sac", 1);
        }
        if (roll < 97) {
            return LogicalItemStack.ofVanilla("minecraft:stick", 1);
        }
        return LogicalItemStack.ofVanilla("minecraft:name_tag", 1);
    }

    private static ItemStack toVanillaStack(LogicalItemStack loot) {
        if (loot.isEmpty()) {
            return ItemStack.EMPTY;
        }
        String id = loot.vanillaItemId().orElse("");
        Item item = switch (id) {
            case "minecraft:cod" -> Items.COD;
            case "minecraft:salmon" -> Items.SALMON;
            case "minecraft:tropical_fish" -> Items.TROPICAL_FISH;
            case "minecraft:pufferfish" -> Items.PUFFERFISH;
            case "minecraft:bone" -> Items.BONE;
            case "minecraft:string" -> Items.STRING;
            case "minecraft:ink_sac" -> Items.INK_SAC;
            case "minecraft:stick" -> Items.STICK;
            case "minecraft:name_tag" -> Items.NAME_TAG;
            case "minecraft:kelp" -> Items.KELP;
            case "minecraft:leather" -> Items.LEATHER;
            case "minecraft:bamboo" -> Items.BAMBOO;
            case "minecraft:saddle" -> Items.SADDLE;
            case "minecraft:nautilus_shell" -> Items.NAUTILUS_SHELL;
            case "minecraft:rotten_flesh" -> Items.ROTTEN_FLESH;
            default -> Items.COD;
        };
        return new ItemStack(item, loot.count());
    }

    private static void openScriptEditor(
            ServerPlayer player, MachineBlockEntity machine, AndroidScriptLogic android) {
        AndroidScriptEditor editor = new AndroidScriptEditor(android.script());
        SimpleContainer container = new SimpleContainer(18);
        refreshEditorItems(container, editor, android);

        player.openMenu(new SimpleMenuProvider(
                (id, inv, p) -> new ChestMenu(MenuType.GENERIC_9x2, id, inv, container, 2) {
                    @Override
                    public void clicked(
                            int slotId, int button, ContainerInput input, Player clicker) {
                        if (slotId >= 0 && slotId < 18) {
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
            case 1 -> editor.append(AndroidInstruction.TURN_RIGHT);
            case 2 -> editor.append(AndroidInstruction.GO_FORWARD);
            case 3 -> editor.append(AndroidInstruction.GO_UP);
            case 4 -> editor.append(AndroidInstruction.DIG_FORWARD);
            case 5 -> editor.append(AndroidInstruction.FARM_FORWARD);
            case 6 -> editor.append(AndroidInstruction.ATTACK_MOBS);
            case 7 -> editor.append(AndroidInstruction.CATCH_FISH);
            case 8 -> editor.append(AndroidInstruction.CHOP_TREE);
            case 9 -> editor.append(AndroidInstruction.WAIT);
            case 10 -> editor.append(AndroidInstruction.INTERFACE_FUEL);
            case 11 -> editor.append(AndroidInstruction.INTERFACE_ITEMS);
            case 12 -> editor.popLast();
            case 13 -> android.setPaused(!android.paused());
            case 17 -> {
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

    private static void handleMemoryCore(ServerPlayer player, PlayerInteractEvent.RightClickBlock event, ItemStack core) {
        Level level = event.getLevel();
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
        var lore = core.get(DataComponents.LORE);
        String stored = lore == null || lore.lines().isEmpty()
                ? ""
                : lore.lines().getFirst().getString();
        if (stored.startsWith("§8") && stored.length() > 2) {
            android.setScript(stored.substring(2));
            player.sendSystemMessage(Component.literal("§aApplied script from Memory Core."));
        } else {
            core.set(DataComponents.LORE, new net.minecraft.world.item.component.ItemLore(
                    List.of(Component.literal("§8" + android.script().source()))));
            player.sendSystemMessage(Component.literal("§aStored android script on Memory Core."));
        }
        event.setCanceled(true);
    }

    private static void refreshEditorItems(
            SimpleContainer container, AndroidScriptEditor editor, AndroidScriptLogic android) {
        container.setItem(0, labeled(Items.DYE.pick(DyeColor.LIME), "Append TURN_LEFT"));
        container.setItem(1, labeled(Items.DYE.pick(DyeColor.GREEN), "Append TURN_RIGHT"));
        container.setItem(2, labeled(Items.DYE.pick(DyeColor.ORANGE), "Append GO_FORWARD"));
        container.setItem(3, labeled(Items.DYE.pick(DyeColor.YELLOW), "Append GO_UP"));
        container.setItem(4, labeled(Items.IRON_PICKAXE, "Append DIG_FORWARD"));
        container.setItem(5, labeled(Items.WHEAT, "Append FARM_FORWARD"));
        container.setItem(6, labeled(Items.IRON_SWORD, "Append ATTACK_MOBS"));
        container.setItem(7, labeled(Items.FISHING_ROD, "Append CATCH_FISH"));
        container.setItem(8, labeled(Items.IRON_AXE, "Append CHOP_TREE"));
        container.setItem(9, labeled(Items.CLOCK, "Append WAIT"));
        container.setItem(10, labeled(Items.COAL, "Append INTERFACE_FUEL"));
        container.setItem(11, labeled(Items.CHEST, "Append INTERFACE_ITEMS"));
        container.setItem(12, labeled(Items.BARRIER, "Pop last"));
        container.setItem(13, labeled(Items.REDSTONE_TORCH, android.paused() ? "Resume" : "Pause"));
        container.setItem(
                14,
                labeled(
                        Items.BLAZE_POWDER,
                        "Fuel "
                                + android.fuel()
                                + " | T"
                                + android.tier()
                                + " "
                                + android.fuelSource().name()));
        container.setItem(17, labeled(Items.WRITABLE_BOOK, "Save: " + editor.source()));
    }

    private static ItemStack labeled(Item item, String name) {
        ItemStack stack = new ItemStack(item);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return stack;
    }
}
