package io.github.imazere.slimefun.bridge.food;

import java.util.Optional;
import java.util.Set;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.bridge.inventory.LogicalItemStackBridge;

/** Upstream juice potions: right-click applies effects and returns a glass bottle (no food eat). */
@EventBusSubscriber(modid = Slimefun.MOD_ID)
public final class JuiceDrinkGameEvents {
    private static final Set<String> JUICES = Set.of(
            "apple_juice",
            "carrot_juice",
            "melon_juice",
            "pumpkin_juice",
            "sweet_berry_juice",
            "glow_berry_juice",
            "golden_apple_juice",
            "christmas_milk",
            "christmas_chocolate_milk",
            "christmas_egg_nog",
            "christmas_apple_cider",
            "christmas_hot_chocolate");

    private JuiceDrinkGameEvents() {}

    @SubscribeEvent
    public static void onDrink(PlayerInteractEvent.RightClickItem event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        Optional<String> path = slimefunPath(event.getItemStack());
        if (path.isEmpty() || !JUICES.contains(path.get())) {
            return;
        }
        Player player = event.getEntity();
        FoodGameEvents.finishJuice(player, path.get());
        consume(event.getItemStack(), event.getHand(), player);
        event.setCanceled(true);
    }

    private static void consume(ItemStack stack, InteractionHand hand, Player player) {
        if (stack.getCount() <= 1) {
            player.setItemInHand(hand, ItemStack.EMPTY);
        } else {
            stack.shrink(1);
        }
    }

    private static Optional<String> slimefunPath(ItemStack stack) {
        return LogicalItemStackBridge.fromItemStack(stack).slimefunId().map(SlimefunItemId::path);
    }
}