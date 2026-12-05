package io.github.imazere.slimefun.api.machine;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Registry of {@link MachineDefinition}s keyed by Slimefun item id.
 */
public final class MachineDefinitionRegistry {
    private final Map<SlimefunItemId, MachineDefinition> definitions = new LinkedHashMap<>();

    public synchronized MachineDefinition register(MachineDefinition definition) {
        Objects.requireNonNull(definition, "definition");
        SlimefunItemId id = definition.id();
        if (definitions.containsKey(id)) {
            throw new IllegalStateException("Machine definition already registered: " + id);
        }
        definitions.put(id, definition);
        return definition;
    }

    public synchronized Optional<MachineDefinition> get(SlimefunItemId id) {
        return Optional.ofNullable(definitions.get(Objects.requireNonNull(id, "id")));
    }

    public synchronized boolean isRegistered(SlimefunItemId id) {
        return definitions.containsKey(Objects.requireNonNull(id, "id"));
    }

    public synchronized Collection<MachineDefinition> all() {
        return Collections.unmodifiableCollection(definitions.values());
    }

    public synchronized int size() {
        return definitions.size();
    }
}
