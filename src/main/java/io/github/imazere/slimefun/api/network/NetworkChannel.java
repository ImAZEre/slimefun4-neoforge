package io.github.imazere.slimefun.api.network;

import java.util.Objects;
import java.util.UUID;

/**
 * Named wireless / tesseract channel linking endpoints across the world.
 */
public final class NetworkChannel {
    private final UUID id;
    private final String name;
    private final NetworkChannelType type;

    public NetworkChannel(UUID id, String name, NetworkChannelType type) {
        this.id = Objects.requireNonNull(id, "id");
        Objects.requireNonNull(name, "name");
        if (name.isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }
        this.name = name;
        this.type = Objects.requireNonNull(type, "type");
    }

    public static NetworkChannel create(String name, NetworkChannelType type) {
        return new NetworkChannel(UUID.randomUUID(), name, type);
    }

    public UUID id() {
        return id;
    }

    public String name() {
        return name;
    }

    public NetworkChannelType type() {
        return type;
    }
}
