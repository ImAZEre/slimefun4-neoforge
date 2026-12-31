package io.github.imazere.slimefun.bridge.guide;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.minecraft.server.permissions.Permissions;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.guide.GuideBookSession;
import io.github.imazere.slimefun.api.guide.GuideMode;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.bridge.inventory.LogicalItemStackBridge;
import io.github.imazere.slimefun.registry.ModDataComponents;

/**
 * Guide book item use, open-on-join, and chat search prompt handling.
 */
@EventBusSubscriber(modid = Slimefun.MOD_ID)
public final class GuideGameEvents {
    public static final SlimefunItemId GUIDE_ID = SlimefunItemId.parse("slimefun:slimefun_guide");

    private GuideGameEvents() {}

    @SubscribeEvent
    public static void onTomeBind(PlayerInteractEvent.RightClickItem event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        ItemStack stack = event.getItemStack();
        if (!isTome(stack)) {
            return;
        }
        String owner = stack.get(ModDataComponents.TOME_OWNER.get());
        if (owner == null || owner.isBlank()) {
            stack.set(ModDataComponents.TOME_OWNER.get(), player.getUUID().toString());
            player.sendSystemMessage(Component.literal("§aTome bound to your research profile."));
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onTomeShare(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getEntity() instanceof ServerPlayer user)) {
            return;
        }
        ItemStack stack = event.getItemStack();
        if (!isTome(stack)) {
            return;
        }
        String ownerRaw = stack.get(ModDataComponents.TOME_OWNER.get());
        if (ownerRaw == null || ownerRaw.isBlank()) {
            return;
        }
        UUID ownerId;
        try {
            ownerId = UUID.fromString(ownerRaw);
        } catch (IllegalArgumentException ex) {
            return;
        }
        if (ownerId.equals(user.getUUID())) {
            user.sendSystemMessage(Component.literal("§cYou cannot share the tome with yourself."));
            event.setCanceled(true);
            return;
        }
        if (!(event.getTarget() instanceof ServerPlayer target)) {
            return;
        }
        var store = Slimefun.api().guide().progress();
        Set<SlimefunItemId> unlocked = store.of(ownerId).unlockedResearches();
        for (SlimefunItemId research : unlocked) {
            store.of(target.getUUID()).grant(research);
        }
        stack.shrink(1);
        user.sendSystemMessage(Component.literal("§aShared bound research with " + target.getGameProfile().name()));
        target.sendSystemMessage(Component.literal("§aYou received research from a Knowledge Sharing Tome."));
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        ItemStack stack = event.getItemStack();
        if (!isGuide(stack)) {
            return;
        }
        event.setCanceled(true);
        GuideMode mode = modeOf(stack);
        if (player.isShiftKeyDown()) {
            GuideBookSession session = GuideSessionTracker.getOrCreate(player);
            session.setMode(mode);
            session.openSettings();
            GuideChestMenu.open(player, session);
            return;
        }
        if (mode.isCheat() && !player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)) {
            player.sendSystemMessage(Component.literal("§cNo permission for cheat guide."));
            return;
        }
        if (!GuideChestMenu.isGuideAllowedInWorld(player)) {
            player.sendSystemMessage(Component.literal("§cSlimefun Guide is disabled in this world."));
            return;
        }
        GuideChestMenu.open(player, mode);
    }

    @SubscribeEvent
    public static void onJoin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (hasGuide(player)) {
            return;
        }
        ItemStack guide = createGuideItem(GuideMode.SURVIVAL);
        if (!guide.isEmpty()) {
            player.getInventory().add(guide);
        }
    }

    @SubscribeEvent
    public static void onChat(ServerChatEvent event) {
        ServerPlayer player = event.getPlayer();
        if (!GuideSearchPrompt.takeIfPending(player.getUUID())) {
            return;
        }
        event.setCanceled(true);
        String term = event.getRawText();
        GuideBookSession session = GuideSessionTracker.getOrCreate(player);
        session.openSearch(term, true);
        GuideChestMenu.open(player, session);
    }

    private static boolean isTome(ItemStack stack) {
        return LogicalItemStackBridge.fromItemStack(stack)
                .slimefunId()
                .filter(id -> "tome_of_knowledge_sharing".equals(id.path()))
                .isPresent();
    }

    public static boolean isGuide(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        String mode = stack.get(ModDataComponents.GUIDE_MODE.get());
        if (mode != null) {
            return true;
        }
        LogicalItemStack logical = LogicalItemStackBridge.fromItemStack(stack);
        return logical.slimefunId().filter(GUIDE_ID::equals).isPresent();
    }

    public static GuideMode modeOf(ItemStack stack) {
        String token = stack.get(ModDataComponents.GUIDE_MODE.get());
        if (token != null) {
            return GuideMode.fromToken(token);
        }
        return GuideMode.SURVIVAL;
    }

    public static ItemStack createGuideItem(GuideMode mode) {
        ItemStack stack =
                LogicalItemStackBridge.toItemStack(LogicalItemStack.ofSlimefun(GUIDE_ID, 1));
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        stack.set(ModDataComponents.GUIDE_MODE.get(), mode.token());
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("Slimefun Guide"));
        return stack;
    }

    private static boolean hasGuide(ServerPlayer player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (isGuide(player.getInventory().getItem(i))) {
                return true;
            }
        }
        return false;
    }
}