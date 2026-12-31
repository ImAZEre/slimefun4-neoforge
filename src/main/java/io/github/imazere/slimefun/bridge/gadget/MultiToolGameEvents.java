package io.github.imazere.slimefun.bridge.gadget;

import java.util.Optional;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.catalog.gameplay.MultiToolGadgetModes;
import io.github.imazere.slimefun.api.catalog.gameplay.MultiToolSpec;
import io.github.imazere.slimefun.api.geo.ChunkGeoSupplies;
import io.github.imazere.slimefun.api.geo.GeoResource;
import io.github.imazere.slimefun.api.item.ItemCharge;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.bridge.inventory.LogicalItemStackBridge;
import io.github.imazere.slimefun.registry.ModDataComponents;

/**
 * Upstream multi-tool: shift cycles gadget modes; use delegates to the same behaviours as the
 * mimicked gadgets (no invented pick/axe/shears modes).
 */
@EventBusSubscriber(modid = Slimefun.MOD_ID)
public final class MultiToolGameEvents {
    private MultiToolGameEvents() {}

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) {
            return;
        }
        ItemStack stack = event.getItemStack();
        Optional<MultiToolSpec> spec = resolve(stack);
        if (spec.isEmpty()) {
            return;
        }
        SlimefunItemId toolId = spec.get().id();
        if (player.isShiftKeyDown()) {
            int next = nextIndex(toolId, readIndex(stack));
            stack.set(ModDataComponents.MULTI_TOOL_MODE.get(), Integer.toString(next));
            String modePath = MultiToolGadgetModes.modeAt(toolId, next);
            player.sendSystemMessage(Component.literal("§aMulti-Tool mode: §e" + modePath));
            event.setCanceled(true);
            return;
        }
        if (!drain(stack, spec.get())) {
            event.setCanceled(true);
            return;
        }
        String gadget = MultiToolGadgetModes.modeAt(toolId, readIndex(stack));
        if (dispatchGadgetUse(player, event, gadget)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        if (player.level().isClientSide() || player.isShiftKeyDown()) {
            return;
        }
        ItemStack stack = event.getItemStack();
        Optional<MultiToolSpec> spec = resolve(stack);
        if (spec.isEmpty()) {
            return;
        }
        if (!drain(stack, spec.get())) {
            event.setCanceled(true);
            return;
        }
        SlimefunItemId toolId = spec.get().id();
        String gadget = MultiToolGadgetModes.modeAt(toolId, readIndex(stack));
        if ("gold_pan".equals(gadget) || "nether_gold_pan".equals(gadget)) {
            if (ToolFxGameEvents.tryPanAtBlock(event, "nether_gold_pan".equals(gadget))) {
                event.setCanceled(true);
            }
            return;
        }
        if (dispatchGadgetUse(player, event, gadget)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onBreakBlock(BreakBlockEvent event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        Player player = event.getPlayer();
        ItemStack stack = player.getMainHandItem();
        if (!resolve(stack).isPresent()) {
            return;
        }
        player.sendSystemMessage(Component.literal("§cMulti-Tools cannot be used as shears."));
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        ItemStack stack = event.getItemStack();
        if (resolve(stack).isEmpty()) {
            return;
        }
        Identifier key = BuiltInRegistries.ENTITY_TYPE.getKey(event.getTarget().getType());
        if (key != null
                && (key.getPath().equals("sheep")
                        || key.getPath().equals("mooshroom")
                        || key.getPath().equals("snow_golem"))) {
            event.setCanceled(true);
        }
    }

    private static boolean dispatchGadgetUse(
            Player player, PlayerInteractEvent event, String gadgetPath) {
        return switch (gadgetPath) {
            case "portable_crafter" -> {
                if (player instanceof ServerPlayer serverPlayer) {
                    serverPlayer.openMenu(new SimpleMenuProvider(
                            (id, inv, p) -> new CraftingMenu(id, inv),
                            Component.translatable("container.crafting")));
                    yield true;
                }
                yield false;
            }
            case "grappling_hook" -> {
                Vec3 look = player.getLookAngle().scale(2.5);
                player.setDeltaMovement(player.getDeltaMovement().add(look));
                yield true;
            }
            case "staff_elemental_wind" -> {
                player.setDeltaMovement(
                        player.getDeltaMovement().add(0, 1.2, 0).scale(1.1));
                player.fallDistance = 0f;
                yield true;
            }
            case "magic_eye_of_ender" -> {
                if (event instanceof PlayerInteractEvent.RightClickBlock block) {
                    int x = block.getPos().getX();
                    int z = block.getPos().getZ();
                    ChunkGeoSupplies.ChunkKey chunk =
                            new ChunkGeoSupplies.ChunkKey(
                                    player.level().dimension().identifier().toString(), x >> 4, z >> 4);
                    Slimefun.api()
                            .geoSupplies()
                            .markScanned(
                                    chunk,
                                    Slimefun.api().geo(),
                                    GeoResource.Dimension.OVERWORLD);
                    yield Slimefun.api().geoSupplies().isScanned(chunk);
                }
                yield false;
            }
            default -> false;
        };
    }

    private static int readIndex(ItemStack stack) {
        String raw = stack.get(ModDataComponents.MULTI_TOOL_MODE.get());
        if (raw == null || raw.isBlank()) {
            return 0;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException ex) {
            return 0;
        }
    }

    private static int nextIndex(SlimefunItemId toolId, int current) {
        int size = MultiToolGadgetModes.modes(toolId).size();
        if (size <= 0) {
            return 0;
        }
        return (current + 1) % size;
    }

    private static boolean drain(ItemStack stack, MultiToolSpec spec) {
        ItemCharge charge = readCharge(stack, spec.capacity());
        if (!charge.remove(MultiToolSpec.USE_COST)) {
            return false;
        }
        writeCharge(stack, charge);
        return true;
    }

    private static Optional<MultiToolSpec> resolve(ItemStack stack) {
        Optional<SlimefunItemId> id = LogicalItemStackBridge.fromItemStack(stack).slimefunId();
        if (id.isEmpty()) {
            return Optional.empty();
        }
        return MultiToolSpec.get(id.get());
    }

    private static ItemCharge readCharge(ItemStack stack, float capacity) {
        Float stored = stack.get(ModDataComponents.ITEM_CHARGE.get());
        float value = stored == null ? capacity : Math.min(capacity, Math.max(0f, stored));
        return new ItemCharge(capacity, value);
    }

    private static void writeCharge(ItemStack stack, ItemCharge charge) {
        stack.set(ModDataComponents.ITEM_CHARGE.get(), charge.stored());
    }
}