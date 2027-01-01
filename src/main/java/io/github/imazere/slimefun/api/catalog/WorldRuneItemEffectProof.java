package io.github.imazere.slimefun.api.catalog;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.catalog.gameplay.RuneItemBindings;
import io.github.imazere.slimefun.api.catalog.gameplay.RuneItemEffects;
import io.github.imazere.slimefun.api.event.ItemUseContext;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

/** Right-click rune activation through the logical item-use registry (NeoForge bridge adds particles). */
public final class WorldRuneItemEffectProof {
    private static final UUID PROOF_PLAYER = UUID.fromString("00000000-0000-0000-0000-000000000099");
    private static volatile Set<SlimefunItemId> cached;

    private WorldRuneItemEffectProof() {}

    public static Set<SlimefunItemId> verified(SlimefunApi api) {
        Set<SlimefunItemId> hit = cached;
        if (hit != null) {
            return hit;
        }
        synchronized (WorldRuneItemEffectProof.class) {
            if (cached != null) {
                return cached;
            }
            RuneItemBindings.register(api);
            Set<SlimefunItemId> ids = new HashSet<>();
            int ordinal = 0;
            for (var entry : api.catalog().entries()) {
                String path = entry.id().path();
                if (!path.startsWith("ancient_rune_") && !"blank_rune".equals(path)) {
                    continue;
                }
                SlimefunItemId id = entry.id();
                UUID player = new UUID(PROOF_PLAYER.getMostSignificantBits(), PROOF_PLAYER.getLeastSignificantBits() + ordinal++);
                ItemUseContext context =
                        new ItemUseContext(id, player, "proof", false, 0, 64, 0, null);
                if (!api.listeners().dispatchItemUse(context)) {
                    continue;
                }
                if ("blank_rune".equals(path) || RuneItemEffects.lastBuff(player) != null) {
                    ids.add(id);
                }
            }
            cached = Set.copyOf(ids);
            return cached;
        }
    }

    static void clearCacheForTests() {
        cached = null;
    }
}