package io.github.imazere.slimefun.api.network;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import io.github.imazere.slimefun.api.machine.MachineLocation;

/**
 * A wireless transmitter / receiver bound to a channel and world location.
 */
public final class WirelessEndpoint {
    public enum Role {
        INPUT,
        OUTPUT,
        BIDIRECTIONAL
    }

    private final UUID id;
    private final MachineLocation location;
    private final NetworkChannelType payloadType;
    private final Role role;
    private UUID channelId;
    private int frequency;

    public WirelessEndpoint(
            UUID id,
            MachineLocation location,
            NetworkChannelType payloadType,
            Role role,
            UUID channelId) {
        this(id, location, payloadType, role, channelId, 0);
    }

    public WirelessEndpoint(
            UUID id,
            MachineLocation location,
            NetworkChannelType payloadType,
            Role role,
            UUID channelId,
            int frequency) {
        this.id = Objects.requireNonNull(id, "id");
        this.location = Objects.requireNonNull(location, "location");
        this.payloadType = Objects.requireNonNull(payloadType, "payloadType");
        this.role = Objects.requireNonNull(role, "role");
        this.channelId = channelId;
        this.frequency = Math.floorMod(frequency, 16);
    }

    public static WirelessEndpoint create(
            MachineLocation location, NetworkChannelType payloadType, Role role) {
        return new WirelessEndpoint(UUID.randomUUID(), location, payloadType, role, null);
    }

    public UUID id() {
        return id;
    }

    public MachineLocation location() {
        return location;
    }

    public NetworkChannelType payloadType() {
        return payloadType;
    }

    public Role role() {
        return role;
    }

    public Optional<UUID> channelId() {
        return Optional.ofNullable(channelId);
    }

    public void bindChannel(UUID channelId) {
        this.channelId = Objects.requireNonNull(channelId, "channelId");
    }

    public void unbindChannel() {
        this.channelId = null;
    }

    /** Cargo channel frequency 0–15 (upstream Cargo Net channels). */
    public int frequency() {
        return frequency;
    }

    public void setFrequency(int frequency) {
        this.frequency = Math.floorMod(frequency, 16);
    }
}
