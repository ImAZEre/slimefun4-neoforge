package io.github.imazere.slimefun.bridge.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.util.Prediction;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.guide.GuideBookSession;
import io.github.imazere.slimefun.api.guide.GuideMode;
import io.github.imazere.slimefun.api.guide.PlayerResearchProgress;
import io.github.imazere.slimefun.api.guide.Research;
import io.github.imazere.slimefun.api.item.SlimefunItem;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.bridge.guide.GuideChestMenu;
import io.github.imazere.slimefun.bridge.guide.GuideGameEvents;
import io.github.imazere.slimefun.bridge.guide.GuideSessionTracker;
import io.github.imazere.slimefun.bridge.item.MinecraftItemBridge;

/**
 * In-game guide commands: items, bindings, groups, researches, unlock, progress, guide, cheat, search.
 */
public final class SlimefunCommands {
    private SlimefunCommands() {}

    public static void onRegisterCommands(RegisterCommandsEvent event) {
        register(event.getDispatcher());
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        var slimefun = dispatcher.register(
                Commands.literal("slimefun")
                        .executes(SlimefunCommands::help)
                        .then(Commands.literal("items").executes(SlimefunCommands::listItems))
                        .then(Commands.literal("bindings").executes(SlimefunCommands::listBindings))
                        .then(Commands.literal("groups").executes(SlimefunCommands::listGroups))
                        .then(Commands.literal("researches").executes(SlimefunCommands::listResearches))
                        .then(Commands.literal("progress").executes(SlimefunCommands::showProgress))
                        .then(
                                Commands.literal("unlock")
                                        .then(
                                                Commands.argument(
                                                                "research",
                                                                StringArgumentType.string())
                                                        .executes(SlimefunCommands::unlockResearch)))
                        .then(Commands.literal("guide").executes(SlimefunCommands::giveOrOpenGuide))
                        .then(Commands.literal("open_guide").executes(SlimefunCommands::openGuideHome))
                        .then(Commands.literal("cheat")
                                .requires(s -> s.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
                                .executes(SlimefunCommands::openCheat))
                        .then(
                                Commands.literal("search")
                                        .then(
                                                Commands.argument("term", StringArgumentType.greedyString())
                                                        .executes(SlimefunCommands::searchGuide))));
        dispatcher.register(Commands.literal("sf").redirect(slimefun));
    }

    private static int help(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        source.sendSuccess(() -> Component.literal("Slimefun commands:"), false);
        source.sendSuccess(() -> Component.literal("  /slimefun items — list registered Slimefun items"), false);
        source.sendSuccess(
                () -> Component.literal("  /slimefun bindings — list Minecraft item/block bindings"), false);
        source.sendSuccess(
                () -> Component.literal("  /slimefun groups — list guide ItemGroups"), false);
        source.sendSuccess(
                () -> Component.literal("  /slimefun researches — list researches"), false);
        source.sendSuccess(
                () -> Component.literal("  /slimefun progress — show unlocked researches"), false);
        source.sendSuccess(
                () -> Component.literal("  /slimefun unlock <id> — unlock a research (costs XP)"), false);
        source.sendSuccess(
                () -> Component.literal("  /slimefun guide — give survival guide book"), false);
        source.sendSuccess(
                () -> Component.literal("  /slimefun open_guide — open survival guide UI"), false);
        source.sendSuccess(
                () -> Component.literal("  /slimefun cheat — open cheat guide (op)"), false);
        source.sendSuccess(
                () -> Component.literal("  /slimefun search <term> — search items in guide"), false);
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

    private static int listGroups(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        var groups = Slimefun.api().guide().itemGroups().all();
        if (groups.isEmpty()) {
            source.sendSuccess(() -> Component.literal("No ItemGroups registered."), false);
            return Command.SINGLE_SUCCESS;
        }
        source.sendSuccess(
                () -> Component.literal("Guide ItemGroups (" + groups.size() + "):"), false);
        for (var group : groups) {
            String parent = group.parentId().map(id -> " parent=" + id).orElse("");
            String line = "  - " + group.id() + " — " + group.displayName()
                    + " [" + group.items().size() + " items]" + parent;
            source.sendSuccess(() -> Component.literal(line), false);
        }
        return groups.size();
    }

    private static int listResearches(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        var researches = Slimefun.api().guide().researches().all();
        if (researches.isEmpty()) {
            source.sendSuccess(() -> Component.literal("No researches registered."), false);
            return Command.SINGLE_SUCCESS;
        }
        PlayerResearchProgress progress = playerProgress(source);
        source.sendSuccess(
                () -> Component.literal("Researches (" + researches.size() + "):"), false);
        for (var research : researches) {
            String unlocked = progress != null && progress.isUnlocked(research.id()) ? " [unlocked]" : "";
            String line = "  - " + research.id() + " — " + research.displayName()
                    + " (cost=" + research.cost() + ", unlocks=" + research.unlockedItems().size() + ")"
                    + unlocked;
            source.sendSuccess(() -> Component.literal(line), false);
        }
        return researches.size();
    }

    private static int showProgress(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        PlayerResearchProgress progress = requireProgress(source);
        if (progress == null) {
            return 0;
        }
        var unlocked = progress.unlockedResearches();
        if (unlocked.isEmpty()) {
            source.sendSuccess(() -> Component.literal("No researches unlocked yet."), false);
            return Command.SINGLE_SUCCESS;
        }
        source.sendSuccess(
                () -> Component.literal("Unlocked researches (" + unlocked.size() + "):"), false);
        for (SlimefunItemId id : unlocked) {
            String name = Slimefun.api()
                    .guide()
                    .researches()
                    .get(id)
                    .map(Research::displayName)
                    .orElse(id.toString());
            source.sendSuccess(() -> Component.literal("  - " + id + " — " + name), false);
        }
        return unlocked.size();
    }

    private static int unlockResearch(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("Only players can unlock researches."));
            return 0;
        }
        String raw = StringArgumentType.getString(context, "research");
        SlimefunItemId id;
        try {
            id = SlimefunItemId.parse(raw.contains(":") ? raw : "slimefun:" + raw);
        } catch (RuntimeException ex) {
            source.sendFailure(Component.literal("Invalid research id: " + raw));
            return 0;
        }
        Research research = Slimefun.api().guide().researches().get(id).orElse(null);
        if (research == null) {
            source.sendFailure(Component.literal("Unknown research: " + id));
            return 0;
        }
        PlayerResearchProgress progress = Slimefun.api().guide().progress().of(player.getUUID());
        if (progress.isUnlocked(id)) {
            source.sendSuccess(() -> Component.literal("Already unlocked: " + research.displayName()), false);
            return Command.SINGLE_SUCCESS;
        }
        int spent = progress.tryUnlock(research, player.experienceLevel);
        if (spent <= 0) {
            source.sendFailure(
                    Component.literal(
                            "Need " + research.cost() + " XP levels (have " + player.experienceLevel + ")."));
            return 0;
        }
        player.giveExperienceLevels(-spent);
        source.sendSuccess(
                () -> Component.literal(
                        "Unlocked " + research.displayName() + " (−" + spent + " levels)."),
                true);
        return spent;
    }

    private static int giveOrOpenGuide(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("Only players can receive the guide."));
            return 0;
        }
        ItemStack guide = GuideGameEvents.createGuideItem(GuideMode.SURVIVAL);
        if (guide.isEmpty()) {
            GuideChestMenu.open(player, GuideMode.SURVIVAL);
            source.sendSuccess(() -> Component.literal("Guide book unbound; opened survival guide UI."), false);
            return Command.SINGLE_SUCCESS;
        }
        if (!player.getInventory().add(guide)) {
            player.drop(guide, false, Prediction.PREDICTED);
        }
        source.sendSuccess(() -> Component.literal("Gave Slimefun Guide (survival)."), false);
        return Command.SINGLE_SUCCESS;
    }

    private static int openGuideHome(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("Only players can open the guide."));
            return 0;
        }
        GuideBookSession session = GuideChestMenu.openSession(player, GuideMode.SURVIVAL);
        GuideChestMenu.open(player, session);
        source.sendSuccess(
                () -> Component.literal(
                        "Guide opened ("
                                + session.visibleGroups().size()
                                + " groups, "
                                + session.visibleResearches().size()
                                + " researches)."),
                false);
        return Command.SINGLE_SUCCESS;
    }

    private static int openCheat(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("Only players can open the cheat guide."));
            return 0;
        }
        GuideChestMenu.open(player, GuideMode.CHEAT);
        source.sendSuccess(() -> Component.literal("Cheat guide opened."), false);
        return Command.SINGLE_SUCCESS;
    }

    private static int searchGuide(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("Only players can search the guide."));
            return 0;
        }
        String term = StringArgumentType.getString(context, "term");
        GuideBookSession session = GuideSessionTracker.getOrCreate(player);
        session.setMode(GuideMode.SURVIVAL);
        session.openSearch(term, true);
        GuideChestMenu.open(player, session);
        source.sendSuccess(() -> Component.literal("Search: " + term), false);
        return Command.SINGLE_SUCCESS;
    }

    private static PlayerResearchProgress playerProgress(CommandSourceStack source) {
        if (source.getEntity() instanceof ServerPlayer player) {
            return Slimefun.api().guide().progress().of(player.getUUID());
        }
        return null;
    }

    private static PlayerResearchProgress requireProgress(CommandSourceStack source) {
        PlayerResearchProgress progress = playerProgress(source);
        if (progress == null) {
            source.sendFailure(Component.literal("Only players have research progress."));
        }
        return progress;
    }
}
