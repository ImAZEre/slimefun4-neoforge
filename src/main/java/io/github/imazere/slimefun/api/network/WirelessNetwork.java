package io.github.imazere.slimefun.api.network;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Registry of wireless channels and endpoints (tesseracts, wireless energy/item points).
 *
 * <p>Transfer of energy/items/fluids between linked endpoints is left to callers that hold the
 * matching network APIs; this class only tracks topology and channel membership.
 */
public final class WirelessNetwork {
    private final Map<UUID, NetworkChannel> channels = new HashMap<>();
    private final Map<String, UUID> channelsByName = new HashMap<>();
    private final Map<UUID, WirelessEndpoint> endpoints = new HashMap<>();

    public synchronized NetworkChannel createChannel(String name, NetworkChannelType type) {
        Objects.requireNonNull(name, "name");
        if (name.isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }
        if (channelsByName.containsKey(name)) {
            throw new IllegalStateException("Channel name already used: " + name);
        }
        NetworkChannel channel = NetworkChannel.create(name, type);
        channels.put(channel.id(), channel);
        channelsByName.put(name, channel.id());
        return channel;
    }

    public synchronized Optional<NetworkChannel> getChannel(UUID id) {
        return Optional.ofNullable(channels.get(Objects.requireNonNull(id, "id")));
    }

    public synchronized Optional<NetworkChannel> getChannelByName(String name) {
        Objects.requireNonNull(name, "name");
        UUID id = channelsByName.get(name);
        return id == null ? Optional.empty() : Optional.ofNullable(channels.get(id));
    }

    public synchronized WirelessEndpoint addEndpoint(WirelessEndpoint endpoint) {
        Objects.requireNonNull(endpoint, "endpoint");
        if (endpoints.containsKey(endpoint.id())) {
            throw new IllegalStateException("Endpoint already registered: " + endpoint.id());
        }
        endpoints.put(endpoint.id(), endpoint);
        return endpoint;
    }

    public synchronized boolean removeEndpoint(UUID id) {
        return endpoints.remove(Objects.requireNonNull(id, "id")) != null;
    }

    public synchronized Optional<WirelessEndpoint> getEndpoint(UUID id) {
        return Optional.ofNullable(endpoints.get(Objects.requireNonNull(id, "id")));
    }

    public synchronized void bind(UUID endpointId, UUID channelId) {
        WirelessEndpoint endpoint = requireEndpoint(endpointId);
        NetworkChannel channel = requireChannel(channelId);
        if (endpoint.payloadType() != NetworkChannelType.MIXED
                && channel.type() != NetworkChannelType.MIXED
                && endpoint.payloadType() != channel.type()) {
            throw new IllegalArgumentException(
                    "Endpoint payload "
                            + endpoint.payloadType()
                            + " incompatible with channel "
                            + channel.type());
        }
        endpoint.bindChannel(channelId);
    }

    public synchronized List<WirelessEndpoint> endpointsOn(UUID channelId) {
        requireChannel(channelId);
        List<WirelessEndpoint> result = new ArrayList<>();
        for (WirelessEndpoint endpoint : endpoints.values()) {
            if (endpoint.channelId().filter(channelId::equals).isPresent()) {
                result.add(endpoint);
            }
        }
        return List.copyOf(result);
    }

    public synchronized List<WirelessEndpoint> inputsOn(UUID channelId) {
        return endpointsOn(channelId).stream()
                .filter(
                        e ->
                                e.role() == WirelessEndpoint.Role.INPUT
                                        || e.role() == WirelessEndpoint.Role.BIDIRECTIONAL)
                .toList();
    }

    public synchronized List<WirelessEndpoint> outputsOn(UUID channelId) {
        return endpointsOn(channelId).stream()
                .filter(
                        e ->
                                e.role() == WirelessEndpoint.Role.OUTPUT
                                        || e.role() == WirelessEndpoint.Role.BIDIRECTIONAL)
                .toList();
    }

    public synchronized Collection<NetworkChannel> channels() {
        return Collections.unmodifiableCollection(channels.values());
    }

    public synchronized Collection<WirelessEndpoint> endpoints() {
        return Collections.unmodifiableCollection(endpoints.values());
    }

    public synchronized int channelCount() {
        return channels.size();
    }

    public synchronized int endpointCount() {
        return endpoints.size();
    }

    private WirelessEndpoint requireEndpoint(UUID id) {
        WirelessEndpoint endpoint = endpoints.get(Objects.requireNonNull(id, "id"));
        if (endpoint == null) {
            throw new IllegalArgumentException("Unknown endpoint: " + id);
        }
        return endpoint;
    }

    private NetworkChannel requireChannel(UUID id) {
        NetworkChannel channel = channels.get(Objects.requireNonNull(id, "id"));
        if (channel == null) {
            throw new IllegalArgumentException("Unknown channel: " + id);
        }
        return channel;
    }
}
