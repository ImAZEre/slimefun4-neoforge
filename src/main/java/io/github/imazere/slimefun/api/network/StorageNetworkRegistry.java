package io.github.imazere.slimefun.api.network;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Holds named/identified {@link StorageNetwork} instances for MSS drive bays and terminals.
 */
public final class StorageNetworkRegistry {
    private final Map<UUID, StorageNetwork> networks = new HashMap<>();

    public synchronized StorageNetwork register(StorageNetwork network) {
        Objects.requireNonNull(network, "network");
        if (networks.containsKey(network.id())) {
            throw new IllegalStateException("Storage network already registered: " + network.id());
        }
        networks.put(network.id(), network);
        return network;
    }

    public synchronized StorageNetwork create(long capacity) {
        StorageNetwork network = StorageNetwork.create(capacity);
        networks.put(network.id(), network);
        return network;
    }

    public synchronized Optional<StorageNetwork> get(UUID id) {
        return Optional.ofNullable(networks.get(Objects.requireNonNull(id, "id")));
    }

    public synchronized boolean remove(UUID id) {
        return networks.remove(Objects.requireNonNull(id, "id")) != null;
    }

    public synchronized Collection<StorageNetwork> all() {
        return Collections.unmodifiableCollection(networks.values());
    }

    public synchronized int size() {
        return networks.size();
    }
}
