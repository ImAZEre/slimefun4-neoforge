package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Supplier;

import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.inventory.MenuSlotRole;
import io.github.imazere.slimefun.api.machine.MachineLocation;
import io.github.imazere.slimefun.api.network.NetworkChannel;
import io.github.imazere.slimefun.api.network.NetworkChannelType;
import io.github.imazere.slimefun.api.network.StorageNetwork;
import io.github.imazere.slimefun.api.network.WirelessEndpoint;
import io.github.imazere.slimefun.api.network.WirelessNetwork;
import io.github.imazere.slimefun.api.tick.TickingMachine;

/**
 * Cargo-node ticker: binds ITEM endpoints onto a per-manager channel (same dimension) and moves
 * stacks between menus (or into / out of the manager {@link StorageNetwork} buffer) with
 * round-robin outputs, honouring INPUT-slot whitelist templates when present.
 */
public final class CargoNetworkLogic implements TickingMachine {
    public enum Mode {
        /** Drives channel transfers each tick (cargo manager / reactor access port). */
        MANAGER,
        /** Supplies items into the transfer graph. */
        INPUT,
        /** Receives items from the transfer graph. */
        OUTPUT,
        /** Voids items in its own menu each tick (trash can). */
        TRASH,
        /** Connector / idle topology member. */
        CONNECTOR
    }

    private static final String DEFAULT_CHANNEL = "slimefun:cargo_default";
    private static final String CHANNEL_PREFIX = "slimefun:cargo@";
    private static final int TRANSFER_BATCH = 16;

    private final String name;
    private final Mode mode;
    private final WirelessNetwork wireless;
    private final WirelessEndpoint endpoint;
    private final StorageNetwork storage;
    private final Supplier<Optional<BlockMenu>> menu;
    private final Function<MachineLocation, Optional<BlockMenu>> menuAt;
    private int transfers;
    private int ticks;
    private int roundRobin;

    public CargoNetworkLogic(
            String name,
            Mode mode,
            WirelessNetwork wireless,
            WirelessEndpoint endpoint,
            StorageNetwork storage,
            Supplier<Optional<BlockMenu>> menu,
            Function<MachineLocation, Optional<BlockMenu>> menuAt) {
        this.name = Objects.requireNonNull(name, "name");
        this.mode = Objects.requireNonNull(mode, "mode");
        this.wireless = Objects.requireNonNull(wireless, "wireless");
        this.endpoint = Objects.requireNonNull(endpoint, "endpoint");
        this.storage = storage;
        this.menu = Objects.requireNonNull(menu, "menu");
        this.menuAt = Objects.requireNonNull(menuAt, "menuAt");
    }

    public String name() {
        return name;
    }

    public Mode mode() {
        return mode;
    }

    public int transfers() {
        return transfers;
    }

    public int ticks() {
        return ticks;
    }

    public WirelessEndpoint endpoint() {
        return endpoint;
    }

    @Override
    public int tick() {
        ticks++;
        if (mode == Mode.TRASH) {
            return voidOwnMenu();
        }
        if (mode == Mode.MANAGER) {
            UUID channelId = ensureManagerChannel();
            long moved = transferRoundRobin(channelId);
            moved += withdrawStorageToOutputs(channelId);
            if (moved > 0) {
                transfers += (int) Math.min(Integer.MAX_VALUE, moved);
                return 1;
            }
            return 0;
        }
        if (mode == Mode.CONNECTOR) {
            Optional<BlockMenu> live = menu.get();
            if (live.isEmpty()) {
                return 0;
            }
            int synced = WorldActionHooks.cargoChestSync().sync(endpoint.location(), live.get());
            if (synced > 0) {
                transfers += synced;
                return 1;
            }
            return 0;
        }
        // INPUT / OUTPUT: topology only; manager drives bind + transfers.
        return 0;
    }

    private int voidOwnMenu() {
        Optional<BlockMenu> live = menu.get();
        if (live.isEmpty()) {
            return 0;
        }
        int voided = MenuProcessing.transferStacks(live.get(), null, TRANSFER_BATCH);
        if (voided > 0) {
            transfers += voided;
            return 1;
        }
        return 0;
    }

    private UUID ensureManagerChannel() {
        Optional<UUID> existing = endpoint.channelId();
        UUID channelId;
        if (existing.isPresent()) {
            channelId = existing.get();
        } else {
            String channelName = CHANNEL_PREFIX + endpoint.location().key();
            NetworkChannel channel = wireless
                    .getChannelByName(channelName)
                    .or(() -> wireless.getChannelByName(DEFAULT_CHANNEL))
                    .orElseGet(() -> wireless.createChannel(channelName, NetworkChannelType.ITEM));
            wireless.bind(endpoint.id(), channel.id());
            channelId = channel.id();
        }
        bindUnboundItemEndpoints(channelId);
        return channelId;
    }

    private void bindUnboundItemEndpoints(UUID channelId) {
        Optional<String> managerDimension = endpoint.location().dimension();
        for (WirelessEndpoint ep : wireless.endpoints()) {
            if (ep.payloadType() != NetworkChannelType.ITEM) {
                continue;
            }
            if (ep.channelId().isPresent()) {
                continue;
            }
            if (managerDimension.isPresent()) {
                Optional<String> epDim = ep.location().dimension();
                if (epDim.isPresent() && !managerDimension.get().equals(epDim.get())) {
                    continue;
                }
            }
            // Frequency channels: only bind endpoints on the same 0–15 channel.
            if (ep.frequency() != endpoint.frequency()) {
                continue;
            }
            wireless.bind(ep.id(), channelId);
        }
    }

    /**
     * One successful transfer per input per tick, walking outputs in round-robin order so chests
     * share load instead of always filling the first output.
     */
    private long transferRoundRobin(UUID channelId) {
        List<WirelessEndpoint> inputs = wireless.inputsOn(channelId);
        List<WirelessEndpoint> outputs = wireless.outputsOn(channelId);
        if (inputs.isEmpty() || outputs.isEmpty()) {
            return 0L;
        }
        long total = 0L;
        int outCount = outputs.size();
        for (WirelessEndpoint input : inputs) {
            if (input.id().equals(endpoint.id())) {
                continue;
            }
            for (int attempt = 0; attempt < outCount; attempt++) {
                int index = Math.floorMod(roundRobin + attempt, outCount);
                WirelessEndpoint output = outputs.get(index);
                if (output.id().equals(input.id())) {
                    continue;
                }
                long moved = move(input.id(), output.id());
                if (moved > 0) {
                    total += moved;
                    roundRobin = Math.floorMod(index + 1, outCount);
                    break;
                }
            }
        }
        return total;
    }

    /** When the manager buffer holds items, push them into channel outputs (round-robin). */
    private long withdrawStorageToOutputs(UUID channelId) {
        if (storage == null || storage.stored() <= 0) {
            return 0L;
        }
        List<WirelessEndpoint> outputs = wireless.outputsOn(channelId);
        if (outputs.isEmpty()) {
            return 0L;
        }
        List<LogicalItemStack> contents = storage.contents();
        if (contents.isEmpty()) {
            return 0L;
        }
        long total = 0L;
        int outCount = outputs.size();
        for (LogicalItemStack stack : contents) {
            if (stack.isEmpty()) {
                continue;
            }
            for (int attempt = 0; attempt < outCount; attempt++) {
                int index = Math.floorMod(roundRobin + attempt, outCount);
                WirelessEndpoint output = outputs.get(index);
                if (output.id().equals(endpoint.id())) {
                    continue;
                }
                Optional<BlockMenu> dest = resolveMenu(output);
                if (dest.isEmpty()) {
                    continue;
                }
                List<LogicalItemStack> allowed = MenuProcessing.filterTemplates(dest.get());
                if (!MenuProcessing.matchesAnyTemplate(stack, allowed)) {
                    continue;
                }
                int take = Math.min(TRANSFER_BATCH, stack.count());
                LogicalItemStack extracted = storage.extract(stack, take);
                if (extracted.isEmpty()) {
                    break;
                }
                // Same destination insert path as menu→menu cargo (INPUT slots, skip filter).
                int leftover = MenuProcessing.insertCargo(dest.get(), extracted);
                int moved = extracted.count() - leftover;
                if (leftover > 0) {
                    storage.insert(extracted.withCount(leftover));
                }
                if (moved > 0) {
                    total += moved;
                    roundRobin = Math.floorMod(index + 1, outCount);
                    break;
                }
            }
        }
        return total;
    }

    private long move(UUID fromId, UUID toId) {
        // Manager orchestrates; it is not an item source in the transfer graph.
        if (fromId.equals(endpoint.id())) {
            return 0L;
        }
        Optional<WirelessEndpoint> from = wireless.getEndpoint(fromId);
        Optional<WirelessEndpoint> to = wireless.getEndpoint(toId);
        if (from.isEmpty() || to.isEmpty()) {
            return 0L;
        }
        Optional<BlockMenu> source = resolveMenu(from.get());
        if (source.isEmpty()) {
            return 0L;
        }
        // Transfers targeting the manager go into its storage buffer when present.
        if (toId.equals(endpoint.id())) {
            List<LogicalItemStack> allowed = MenuProcessing.filterTemplates(source.get());
            return bufferIntoStorage(source.get(), allowed);
        }
        Optional<BlockMenu> dest = resolveMenu(to.get());
        if (dest.isPresent()) {
            List<LogicalItemStack> allowed = combineFilters(source.get(), dest.get());
            return MenuProcessing.transferStacksMatching(
                    source.get(), dest.get(), TRANSFER_BATCH, allowed);
        }
        List<LogicalItemStack> allowed = MenuProcessing.filterTemplates(source.get());
        return bufferIntoStorage(source.get(), allowed);
    }

    /**
     * INPUT-slot stacks on either endpoint act as whitelist templates. Empty on both sides = allow
     * all. When both sides declare templates, only identities present on both may move.
     */
    private static List<LogicalItemStack> combineFilters(BlockMenu source, BlockMenu dest) {
        List<LogicalItemStack> sourceFilters = MenuProcessing.filterTemplates(source);
        List<LogicalItemStack> destFilters = MenuProcessing.filterTemplates(dest);
        if (sourceFilters.isEmpty()) {
            return destFilters;
        }
        if (destFilters.isEmpty()) {
            return sourceFilters;
        }
        List<LogicalItemStack> intersection = new ArrayList<>();
        for (LogicalItemStack sourceFilter : sourceFilters) {
            if (MenuProcessing.matchesAnyTemplate(sourceFilter, destFilters)) {
                intersection.add(sourceFilter);
            }
        }
        // No overlap → sentinel that matches nothing (empty list would mean allow-all).
        return intersection.isEmpty() ? List.of(LogicalItemStack.EMPTY) : intersection;
    }

    private long bufferIntoStorage(BlockMenu source, List<LogicalItemStack> allowed) {
        if (storage == null) {
            return 0L;
        }
        Optional<LogicalItemStack> extracted = source.findFirst(MenuSlotRole.OUTPUT)
                .or(() -> source.findFirst(MenuSlotRole.BOTH))
                .or(() -> source.findFirst(MenuSlotRole.INPUT));
        if (extracted.isEmpty()) {
            return 0L;
        }
        LogicalItemStack stack = extracted.get();
        if (!MenuProcessing.matchesAnyTemplate(stack, allowed)) {
            return 0L;
        }
        int take = Math.min(TRANSFER_BATCH, stack.count());
        int inserted = storage.insert(stack.withCount(take));
        if (inserted <= 0) {
            return 0L;
        }
        source.extract(stack, inserted);
        return inserted;
    }

    private Optional<BlockMenu> resolveMenu(WirelessEndpoint ep) {
        Optional<BlockMenu> at = menuAt.apply(ep.location());
        if (at.isPresent()) {
            return at;
        }
        if (ep.id().equals(endpoint.id())) {
            return menu.get();
        }
        return Optional.empty();
    }
}
