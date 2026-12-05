package io.github.imazere.slimefun.api.guide;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Registers {@link Research} definitions for player unlock via {@link ResearchProgressStore}.
 */
public final class ResearchRegistry {
    private final Map<SlimefunItemId, Research> researches = new LinkedHashMap<>();

    public synchronized Research register(Research research) {
        Objects.requireNonNull(research, "research");
        if (researches.containsKey(research.id())) {
            throw new IllegalStateException("Research already registered: " + research.id());
        }
        researches.put(research.id(), research);
        return research;
    }

    public synchronized Optional<Research> get(SlimefunItemId id) {
        return Optional.ofNullable(researches.get(Objects.requireNonNull(id, "id")));
    }

    public synchronized Optional<Research> byUnlockedItem(SlimefunItemId itemId) {
        Objects.requireNonNull(itemId, "itemId");
        for (Research research : researches.values()) {
            if (research.unlockedItems().contains(itemId)) {
                return Optional.of(research);
            }
        }
        return Optional.empty();
    }

    public synchronized Collection<Research> all() {
        return Collections.unmodifiableCollection(researches.values());
    }

    public synchronized int size() {
        return researches.size();
    }
}
