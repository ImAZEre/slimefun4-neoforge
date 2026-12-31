package io.github.imazere.slimefun.api.catalog.gameplay;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

/** Item-use hooks for ancient runes (buff on activation; altar crafting is separate proof). */
public final class RuneItemBindings {
    private static volatile boolean registered;

    private RuneItemBindings() {}

    public static void register(SlimefunApi api) {
        if (registered) {
            return;
        }
        synchronized (RuneItemBindings.class) {
            if (registered) {
                return;
            }
            for (var entry : api.catalog().entries()) {
                String path = entry.id().path();
                if (!path.startsWith("ancient_rune_") && !"blank_rune".equals(path)) {
                    continue;
                }
                SlimefunItemId id = entry.id();
                api.listeners().onItemUse(id, context -> RuneItemEffects.onUse(context));
            }
            registered = true;
        }
    }
}