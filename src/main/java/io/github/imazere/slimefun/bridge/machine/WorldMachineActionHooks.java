package io.github.imazere.slimefun.bridge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.animal.cow.MushroomCow;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.catalog.gameplay.ExpCollectorLogic;
import io.github.imazere.slimefun.api.catalog.gameplay.GrowthAcceleratorLogic;
import io.github.imazere.slimefun.api.catalog.gameplay.ProduceCollectorLogic;
import io.github.imazere.slimefun.api.catalog.gameplay.WorldActionHooks;
import io.github.imazere.slimefun.api.fluid.FluidStack;
import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.inventory.MenuSlotRole;
import io.github.imazere.slimefun.api.machine.MachineLocation;
import io.github.imazere.slimefun.api.machine.PlacedMachine;
import io.github.imazere.slimefun.bridge.inventory.LogicalItemStackBridge;

/**
 * NeoForge world actors for placers, assemblers, growth, pumps, FE push, and cargo chests.
 */
public final class WorldMachineActionHooks {
    private WorldMachineActionHooks() {}

    public static void install() {
        WorldActionHooks.installBlockPlacer(WorldMachineActionHooks::placeBlock);
        WorldActionHooks.installEntitySpawn(WorldMachineActionHooks::spawnEntity);
        WorldActionHooks.installGrowth(WorldMachineActionHooks::accelerateGrowth);
        WorldActionHooks.installFluidPump(WorldMachineActionHooks::pumpWorldFluid);
        WorldActionHooks.installFeNeighborPush(WorldMachineActionHooks::pushFe);
        WorldActionHooks.installCargoChestSync(WorldMachineActionHooks::syncCargoChests);
        WorldActionHooks.installProduceAnimals(WorldMachineActionHooks::hasProduceAnimal);
        WorldActionHooks.installExpVacuum(WorldMachineActionHooks::vacuumExperience);
        WorldActionHooks.installEnchantTransfer(
                io.github.imazere.slimefun.api.catalog.gameplay.AutoEnchanterLogic::logicalTransfer);
    }

    public static boolean hasProduceAnimal(
            MachineLocation origin, int radius, ProduceCollectorLogic.ProduceKind kind) {
        ServerLevel level = resolveLevel(origin);
        if (level == null) {
            return false;
        }
        AABB box = new AABB(blockPos(origin)).inflate(radius);
        return switch (kind) {
            case MILK -> !level.getEntitiesOfClass(Cow.class, box, cow -> cow.isAlive() && !cow.isBaby())
                            .isEmpty()
                    || !level.getEntitiesOfClass(Goat.class, box, goat -> goat.isAlive() && !goat.isBaby())
                            .isEmpty();
            case MUSHROOM_STEW -> !level.getEntitiesOfClass(
                            MushroomCow.class, box, cow -> cow.isAlive() && !cow.isBaby())
                    .isEmpty();
        };
    }

    public static int vacuumExperience(MachineLocation origin, int radius) {
        ServerLevel level = resolveLevel(origin);
        if (level == null) {
            return 0;
        }
        AABB box = new AABB(blockPos(origin)).inflate(radius);
        int total = 0;
        for (ExperienceOrb orb : level.getEntitiesOfClass(ExperienceOrb.class, box, ExperienceOrb::isAlive)) {
            total += Math.max(0, orb.getValue());
            orb.discard();
            // Upstream vacuums one orb per energy tick.
            break;
        }
        return total;
    }

    public static boolean placeBlock(MachineLocation origin, LogicalItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        ServerLevel level = resolveLevel(origin);
        if (level == null) {
            return false;
        }
        ItemStack item = LogicalItemStackBridge.toItemStack(stack.withCount(1));
        if (item.isEmpty() || !(item.getItem() instanceof BlockItem blockItem)) {
            return false;
        }
        BlockPos base = blockPos(origin);
        for (Direction dir : Direction.values()) {
            BlockPos target = base.relative(dir);
            if (!level.getBlockState(target).canBeReplaced()) {
                continue;
            }
            BlockState state = blockItem.getBlock().defaultBlockState();
            if (!state.canSurvive(level, target)) {
                continue;
            }
            return level.setBlock(target, state, Block.UPDATE_ALL);
        }
        return false;
    }

    public static boolean spawnEntity(MachineLocation origin, String entityId) {
        ServerLevel level = resolveLevel(origin);
        if (level == null) {
            return false;
        }
        EntityType<?> type = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE
                .getValue(Identifier.parse(entityId));
        if (type == null) {
            return false;
        }
        BlockPos pos = blockPos(origin).above();
        var entity = type.create(level, EntitySpawnReason.SPAWNER);
        if (entity == null) {
            return false;
        }
        entity.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
        return level.addFreshEntity(entity);
    }

    public static int accelerateGrowth(MachineLocation origin, int radius, GrowthAcceleratorLogic.Mode mode) {
        ServerLevel level = resolveLevel(origin);
        if (level == null) {
            return 0;
        }
        BlockPos center = blockPos(origin);
        if (mode == GrowthAcceleratorLogic.Mode.ANIMAL) {
            AABB box = new AABB(center).inflate(radius);
            for (AgeableMob mob : level.getEntitiesOfClass(AgeableMob.class, box)) {
                if (mob.isBaby()) {
                    mob.ageUp(2000);
                    return 1;
                }
            }
            return 0;
        }
        if (mode == GrowthAcceleratorLogic.Mode.AUTO_BREED) {
            AABB box = new AABB(center).inflate(radius, 2.0, radius);
            for (net.minecraft.world.entity.animal.Animal animal :
                    level.getEntitiesOfClass(net.minecraft.world.entity.animal.Animal.class, box)) {
                if (!animal.isBaby() && animal.canFallInLove() && !animal.isInLove()) {
                    animal.setInLoveTime(600);
                    level.sendParticles(
                            net.minecraft.core.particles.ParticleTypes.HEART,
                            animal.getX(),
                            animal.getEyeY(),
                            animal.getZ(),
                            8,
                            0.2,
                            0.2,
                            0.2,
                            0.0);
                    return 1;
                }
            }
            return 0;
        }
        if (mode == GrowthAcceleratorLogic.Mode.CROP) {
            for (int x = -radius; x <= radius; x++) {
                for (int z = -radius; z <= radius; z++) {
                    BlockPos pos = center.offset(x, 0, z);
                    BlockState state = level.getBlockState(pos);
                    if (growCropAcceleratorBlock(level, pos, state)) {
                        level.sendParticles(
                                net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER,
                                pos.getX() + 0.5,
                                pos.getY() + 0.5,
                                pos.getZ() + 0.5,
                                4,
                                0.1,
                                0.1,
                                0.1,
                                0.02);
                        return 1;
                    }
                }
            }
            return 0;
        }
        for (BlockPos pos : BlockPos.betweenClosed(
                center.offset(-radius, -1, -radius), center.offset(radius, 2, radius))) {
            BlockState state = level.getBlockState(pos);
            if (mode == GrowthAcceleratorLogic.Mode.TREE
                    && state.getBlock() instanceof SaplingBlock sapling) {
                sapling.advanceTree(level, pos, state, level.getRandom());
                return 1;
            }
        }
        return 0;
    }

    private static boolean growCropAcceleratorBlock(ServerLevel level, BlockPos pos, BlockState state) {
        Block block = state.getBlock();
        if (block instanceof CropBlock crop) {
            if (!crop.isMaxAge(state)) {
                level.setBlock(
                        pos,
                        crop.getStateForAge(Math.min(crop.getMaxAge(), crop.getAge(state) + 1)),
                        Block.UPDATE_ALL);
                return true;
            }
            return false;
        }
        if (block instanceof StemBlock) {
            int age = state.getValue(StemBlock.AGE);
            if (age < StemBlock.MAX_AGE) {
                level.setBlock(pos, state.setValue(StemBlock.AGE, age + 1), Block.UPDATE_ALL);
                return true;
            }
            return false;
        }
        if (block instanceof CocoaBlock) {
            int age = state.getValue(CocoaBlock.AGE);
            if (age < CocoaBlock.MAX_AGE) {
                level.setBlock(pos, state.setValue(CocoaBlock.AGE, age + 1), Block.UPDATE_ALL);
                return true;
            }
            return false;
        }
        if (block instanceof SweetBerryBushBlock) {
            int age = state.getValue(SweetBerryBushBlock.AGE);
            if (age < SweetBerryBushBlock.MAX_AGE) {
                level.setBlock(pos, state.setValue(SweetBerryBushBlock.AGE, age + 1), Block.UPDATE_ALL);
                return true;
            }
            return false;
        }
        if (block instanceof NetherWartBlock) {
            int age = state.getValue(NetherWartBlock.AGE);
            if (age < NetherWartBlock.MAX_AGE) {
                level.setBlock(pos, state.setValue(NetherWartBlock.AGE, age + 1), Block.UPDATE_ALL);
                return true;
            }
            return false;
        }
        return false;
    }

    public static long pumpWorldFluid(MachineLocation origin, io.github.imazere.slimefun.api.fluid.FluidTank tank) {
        ServerLevel level = resolveLevel(origin);
        if (level == null || tank == null) {
            return 0L;
        }
        BlockPos pos = blockPos(origin).below();
        var fluid = level.getFluidState(pos);
        if (!fluid.isSource()) {
            return 0L;
        }
        String fluidId = fluid.is(net.minecraft.world.level.material.Fluids.LAVA)
                ? "minecraft:lava"
                : "minecraft:water";
        long inserted = tank.insert(FluidStack.of(fluidId, 1000));
        if (inserted > 0) {
            level.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
        return inserted;
    }

    public static long pushFe(MachineLocation origin, long joules) {
        ServerLevel level = resolveLevel(origin);
        if (level == null || joules <= 0) {
            return 0L;
        }
        PlacedMachine placed = Synced.machine(origin);
        if (placed == null || placed.energyId().isEmpty()) {
            return 0L;
        }
        var node = Slimefun.api().energy().getNode(placed.energyId().get()).orElse(null);
        if (node == null || node.stored() <= 0) {
            return 0L;
        }
        long budget = Math.min(joules, node.stored());
        long pushed = 0L;
        BlockPos base = blockPos(origin);
        for (Direction dir : Direction.values()) {
            if (budget <= 0) {
                break;
            }
            BlockPos neighbor = base.relative(dir);
            EnergyHandler handler = level.getCapability(Capabilities.Energy.BLOCK, neighbor, dir.getOpposite());
            if (handler == null) {
                continue;
            }
            try (Transaction tx = Transaction.open(null)) {
                int want = (int) Math.min(Integer.MAX_VALUE, budget);
                int accepted = handler.insert(want, tx);
                if (accepted > 0) {
                    tx.commit();
                    long taken = node.extract(accepted);
                    pushed += taken;
                    budget -= taken;
                }
            }
        }
        return pushed;
    }

    public static int syncCargoChests(MachineLocation location, BlockMenu menu) {
        if (menu == null) {
            return 0;
        }
        ServerLevel level = resolveLevel(location);
        if (level == null) {
            return 0;
        }
        BlockPos base = blockPos(location);
        int moved = 0;
        for (Direction dir : Direction.values()) {
            BlockEntity be = level.getBlockEntity(base.relative(dir));
            if (!(be instanceof Container container)) {
                continue;
            }
            // Pull from chest into menu OUTPUT/BOTH.
            for (int i = 0; i < container.getContainerSize() && moved < 4; i++) {
                ItemStack stack = container.getItem(i);
                if (stack.isEmpty()) {
                    continue;
                }
                LogicalItemStack logical = LogicalItemStackBridge.fromItemStack(stack.copyWithCount(1));
                if (logical.isEmpty()) {
                    continue;
                }
                if (menu.insert(logical) == 0) {
                    stack.shrink(1);
                    moved++;
                }
            }
            // Push from menu INPUT into chest.
            for (int slot = 0; slot < menu.size() && moved < 8; slot++) {
                var spec = menu.preset().slot(slot);
                if (spec.isEmpty()) {
                    continue;
                }
                MenuSlotRole role = spec.get().role();
                if (role != MenuSlotRole.INPUT && role != MenuSlotRole.OUTPUT && role != MenuSlotRole.BOTH) {
                    continue;
                }
                LogicalItemStack stack = menu.get(slot);
                if (stack.isEmpty()) {
                    continue;
                }
                ItemStack item = LogicalItemStackBridge.toItemStack(stack.withCount(1));
                if (item.isEmpty()) {
                    continue;
                }
                boolean inserted = false;
                for (int i = 0; i < container.getContainerSize(); i++) {
                    ItemStack dest = container.getItem(i);
                    if (dest.isEmpty()) {
                        container.setItem(i, item);
                        inserted = true;
                        break;
                    }
                    if (ItemStack.isSameItemSameComponents(dest, item) && dest.getCount() < dest.getMaxStackSize()) {
                        dest.grow(1);
                        inserted = true;
                        break;
                    }
                }
                if (inserted) {
                    int left = stack.count() - 1;
                    menu.set(slot, left <= 0 ? LogicalItemStack.EMPTY : stack.withCount(left));
                    moved++;
                }
            }
        }
        return moved;
    }

    private static BlockPos blockPos(MachineLocation origin) {
        return new BlockPos(origin.x().orElse(0), origin.y().orElse(64), origin.z().orElse(0));
    }

    private static ServerLevel resolveLevel(MachineLocation origin) {
        var server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            return null;
        }
        String dim = origin.dimension().orElse("minecraft:overworld");
        for (ServerLevel level : server.getAllLevels()) {
            if (level.dimension().identifier().toString().equals(dim)) {
                return level;
            }
        }
        return server.overworld();
    }

    private static final class Synced {
        private static PlacedMachine machine(MachineLocation origin) {
            return Slimefun.api().worldMachines().get(origin).orElse(null);
        }
    }
}
