package io.github.imazere.slimefun.bridge.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.item.SlimefunItem;
import io.github.imazere.slimefun.bridge.item.MinecraftItemBridge;

/**
 * Minimal in-game guide commands: list registered Slimefun items and Minecraft bindings.
 *
 * <p>Commands: {@code /slimefun}, {@code /slimefun items}, {@code /slimefun bindings}.
 */
public final class SlimefunCommands {
    private SlimefunCommands() {}

    public static void onRegisterCommands(RegisterCommandsEvent event) {
        register(event.getDispatcher());
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
                Commands.literal("slimefun")
                        .executes(SlimefunCommands::help)
                        .then(Commands.literal("items").executes(SlimefunCommands::listItems))
                        .then(Commands.literal("bindings").executes(SlimefunCommands::listBindings)));
    }

    private static int help(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        source.sendSuccess(() -> Component.literal("Slimefun commands:"), false);
        source.sendSuccess(() -> Component.literal("  /slimefun items — list registered Slimefun items"), false);
        source.sendSuccess(
                () -> Component.literal("  /slimefun bindings — list Minecraft item/block bindings"), false);
        return Command.SINGLE_SUCCESS;
    }

    private static int listItems(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        var items = Slimefun.api().items().all();
        if (items.isEmpty()) {
            source.sendSuccess(() -> Component.literal("No Slimefun items registered."), false);
            return Command.SINGLE_SUCCESS;
        }
        source.sendSuccess(
                () -> Component.literal("Registered Slimefun items (" + items.size() + "):"), false);
        for (SlimefunItem item : items) {
            String line = "  - " + item.getId() + " — " + item.getDisplayName()
                    + (item.isEnabled() ? "" : " [disabled]");
            source.sendSuccess(() -> Component.literal(line), false);
        }
        return items.size();
    }

    private static int listBindings(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        MinecraftItemBridge bridge = Slimefun.getInstance().itemBridge();
        var bindings = bridge.all();
        if (bindings.isEmpty()) {
            source.sendSuccess(() -> Component.literal("No Minecraft item/block bindings."), false);
            return Command.SINGLE_SUCCESS;
        }
        source.sendSuccess(
                () -> Component.literal("Minecraft bindings (" + bindings.size() + "):"), false);
        bindings.forEach(binding -> {
            String kind = binding.hasBlock() ? "block+item" : "item";
            source.sendSuccess(
                    () -> Component.literal("  - " + binding.id() + " (" + kind + ")"), false);
        });
        return bindings.size();
    }
}
