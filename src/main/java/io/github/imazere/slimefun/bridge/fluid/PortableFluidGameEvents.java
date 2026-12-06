package io.github.imazere.slimefun.bridge.fluid;

import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jspecify.annotations.Nullable;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.entity.player.UseItemOnBlockEvent;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.fluid.ItemAccessFluidHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.registry.ModDataComponents;

/**
 * Registers {@code Capabilities.Fluid.ITEM} for the portable tank sample and moves fluid between
 * the held item and adjacent {@code Fluid.BLOCK} handlers on use.
 */
@EventBusSubscriber(modid = Slimefun.MOD_ID)
public final class PortableFluidGameEvents {
    public static final SlimefunItemId PORTABLE_TANK_ID =
            SlimefunItemId.parse("slimefun:portable_tank");
    public static final int CAPACITY_MB = 8_000;

    private PortableFluidGameEvents() {}

    @SubscribeEvent
    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        if (!Slimefun.isLoaded()) {
            return;
        }
        Slimefun.getInstance()
                .itemBridge()
                .get(PORTABLE_TANK_ID)
                .ifPresent(binding -> event.registerItem(
                        Capabilities.Fluid.ITEM,
                        (stack, access) -> new ItemAccessFluidHandler(
                                access, ModDataComponents.PORTABLE_FLUID.get(), CAPACITY_MB),
                        binding.item().get()));
    }

    @SubscribeEvent
    public static void useOnBlock(UseItemOnBlockEvent event) {
        if (event.getUsePhase() != UseItemOnBlockEvent.UsePhase.ITEM_AFTER_BLOCK) {
            return;
        }
        if (!(event.getPlayer() instanceof ServerPlayer player)) {
            return;
        }
        ItemStack stack = event.getItemStack();
        if (stack.isEmpty()) {
            return;
        }
        if (Slimefun.getInstance().itemBridge().get(PORTABLE_TANK_ID).isEmpty()) {
            return;
        }
        if (!Slimefun.getInstance()
                .itemBridge()
                .get(PORTABLE_TANK_ID)
                .map(b -> stack.is(b.item().get()))
                .orElse(false)) {
            return;
        }
        BlockEntity be = event.getLevel().getBlockEntity(event.getPos());
        if (be == null) {
            return;
        }
        Direction face = event.getFace();
        ResourceHandler<FluidResource> blockHandler =
                event.getLevel().getCapability(Capabilities.Fluid.BLOCK, event.getPos(), face);
        if (blockHandler == null) {
            return;
        }
        ItemAccess itemAccess = ItemAccess.forPlayerInteraction(player, event.getHand()).oneByOne();
        @Nullable ResourceHandler<FluidResource> itemHandler =
                itemAccess.getCapability(Capabilities.Fluid.ITEM);
        if (itemHandler == null) {
            return;
        }
        boolean moved = false;
        try (Transaction tx = Transaction.openRoot()) {
            // Prefer emptying the item into the block; if nothing moved, fill from the block.
            long inserted = transferAll(itemHandler, blockHandler, tx);
            if (inserted == 0) {
                inserted = transferAll(blockHandler, itemHandler, tx);
            }
            if (inserted > 0) {
                tx.commit();
                moved = true;
            }
        }
        if (moved) {
            event.cancelWithResult(InteractionResult.SUCCESS);
        }
    }

    private static long transferAll(
            ResourceHandler<FluidResource> from,
            ResourceHandler<FluidResource> to,
            Transaction tx) {
        long moved = 0;
        for (int i = 0; i < from.size(); i++) {
            FluidResource resource = from.getResource(i);
            if (resource.isEmpty()) {
                continue;
            }
            int available = (int) Math.min(Integer.MAX_VALUE, from.getAmountAsLong(i));
            if (available <= 0) {
                continue;
            }
            int extracted = from.extract(i, resource, available, tx);
            if (extracted <= 0) {
                continue;
            }
            int accepted = to.insert(resource, extracted, tx);
            int leftover = extracted - accepted;
            if (leftover > 0) {
                from.insert(i, resource, leftover, tx);
            }
            moved += accepted;
        }
        return moved;
    }
}
