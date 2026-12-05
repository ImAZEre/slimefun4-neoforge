package io.github.imazere.slimefun.api.multiblock;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Registry of {@link MultiblockDefinition}s keyed by trigger {@link SlimefunItemId}.
 */
public final class MultiblockRegistry {
    private final Map<SlimefunItemId, MultiblockDefinition> definitions = new LinkedHashMap<>();

    public synchronized MultiblockDefinition register(MultiblockDefinition definition) {
        Objects.requireNonNull(definition, "definition");
        SlimefunItemId id = definition.id();
        if (definitions.containsKey(id)) {
            throw new IllegalStateException("Multiblock already registered: " + id);
        }
        definitions.put(id, definition);
        return definition;
    }

    public synchronized Optional<MultiblockDefinition> get(SlimefunItemId id) {
        return Optional.ofNullable(definitions.get(Objects.requireNonNull(id, "id")));
    }

    public synchronized boolean isRegistered(SlimefunItemId id) {
        return definitions.containsKey(Objects.requireNonNull(id, "id"));
    }

    /**
     * Tries to match any registered multiblock whose origin matcher accepts {@code triggerBlockId}
     * at the given origin.
     */
    public synchronized Optional<MatchedMultiblock> matchAt(
            StructureWorldView world, int originX, int originY, int originZ, String triggerBlockId) {
        Objects.requireNonNull(world, "world");
        Objects.requireNonNull(triggerBlockId, "triggerBlockId");
        for (MultiblockDefinition definition : definitions.values()) {
            if (!definition.pattern().originMatcher().matches(triggerBlockId)) {
                continue;
            }
            Optional<MatchedMultiblock> matched =
                    MultiblockMatcher.match(definition, world, originX, originY, originZ);
            if (matched.isPresent()) {
                return matched;
            }
        }
        return Optional.empty();
    }

    public synchronized Collection<MultiblockDefinition> all() {
        return Collections.unmodifiableCollection(definitions.values());
    }

    public synchronized int size() {
        return definitions.size();
    }
}
