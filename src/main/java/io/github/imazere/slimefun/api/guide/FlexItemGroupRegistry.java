package io.github.imazere.slimefun.api.guide;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Registry of {@link FlexItemGroup} custom-open guide categories.
 */
public final class FlexItemGroupRegistry {
    private final Map<SlimefunItemId, FlexItemGroup> groups = new LinkedHashMap<>();

    public synchronized FlexItemGroup register(FlexItemGroup group) {
        Objects.requireNonNull(group, "group");
        if (groups.containsKey(group.id())) {
            throw new IllegalStateException("FlexItemGroup already registered: " + group.id());
        }
        groups.put(group.id(), group);
        return group;
    }

    public synchronized Optional<FlexItemGroup> get(SlimefunItemId id) {
        return Optional.ofNullable(groups.get(Objects.requireNonNull(id, "id")));
    }

    public synchronized boolean isFlex(SlimefunItemId id) {
        return groups.containsKey(Objects.requireNonNull(id, "id"));
    }

    public synchronized Collection<FlexItemGroup> all() {
        return Collections.unmodifiableCollection(groups.values());
    }
}
