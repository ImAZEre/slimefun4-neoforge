package io.github.imazere.slimefun.api.guide;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Registers guide {@link ItemGroup} categories for addon catalog organization.
 */
public final class ItemGroupRegistry {
    private final Map<SlimefunItemId, ItemGroup> groups = new LinkedHashMap<>();

    public synchronized ItemGroup register(ItemGroup group) {
        Objects.requireNonNull(group, "group");
        if (groups.containsKey(group.id())) {
            throw new IllegalStateException("ItemGroup already registered: " + group.id());
        }
        if (group.parentId().isPresent() && !groups.containsKey(group.parentId().get())) {
            // Parent may be registered later; allow forward refs but warn via getChildren later.
        }
        groups.put(group.id(), group);
        return group;
    }

    public synchronized Optional<ItemGroup> get(SlimefunItemId id) {
        return Optional.ofNullable(groups.get(Objects.requireNonNull(id, "id")));
    }

    public synchronized Collection<ItemGroup> all() {
        return Collections.unmodifiableCollection(groups.values());
    }

    public synchronized List<ItemGroup> roots() {
        List<ItemGroup> roots = new ArrayList<>();
        for (ItemGroup group : groups.values()) {
            if (group.parentId().isEmpty()) {
                roots.add(group);
            }
        }
        return List.copyOf(roots);
    }

    public synchronized List<ItemGroup> childrenOf(SlimefunItemId parentId) {
        Objects.requireNonNull(parentId, "parentId");
        List<ItemGroup> children = new ArrayList<>();
        for (ItemGroup group : groups.values()) {
            if (group.parentId().filter(parentId::equals).isPresent()) {
                children.add(group);
            }
        }
        return List.copyOf(children);
    }

    public synchronized int size() {
        return groups.size();
    }
}
