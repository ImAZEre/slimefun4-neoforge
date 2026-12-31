package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

/** Item-use hooks for ancient runes (buff on activation; altar crafting is separate proof). */
public final class RuneItemBindings {
    private static final Set<SlimefunApi> REGISTERED =
            Collections.newSetFromMap(new IdentityHashMap<>());

    private RuneItemBindings() {}

    public static void register(SlimefunApi api) {
        synchronized (RuneItemBindings.class) {
            if (!REGISTERED.add(api)) {
                return;
            }
            for (var entry : api.catalog().entries()) {
                String path = entry.id().path();
                if (!path.startsWith("ancient_rune_") && !"blank_rune".equals(path)) {
                    continue;
                }
                SlimefunItemId id = entry.id();
                api.listeners().onItemUse(id, RuneItemEffects::onUse);
            }
        }
    }
}