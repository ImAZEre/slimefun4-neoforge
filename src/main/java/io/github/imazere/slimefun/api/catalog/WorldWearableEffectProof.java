package io.github.imazere.slimefun.api.catalog;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.catalog.gameplay.BackpackSpec;
import io.github.imazere.slimefun.api.catalog.gameplay.BackpackUseBindings;
import io.github.imazere.slimefun.api.catalog.gameplay.JetBootsFlight;
import io.github.imazere.slimefun.api.catalog.gameplay.JetBootsSpec;
import io.github.imazere.slimefun.api.catalog.gameplay.JetpackFlight;
import io.github.imazere.slimefun.api.catalog.gameplay.JetpackSpec;
import io.github.imazere.slimefun.api.catalog.gameplay.MultiToolBindings;
import io.github.imazere.slimefun.api.catalog.gameplay.MultiToolSpec;
import io.github.imazere.slimefun.api.catalog.gameplay.ToolWorldBindings;
import io.github.imazere.slimefun.api.event.ItemUseContext;
import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.item.ItemCharge;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

/** Jetpacks, jet boots, backpacks, and multi-tools via logical thrust / storage / mode cycle. */
public final class WorldWearableEffectProof {
    private static final UUID PROOF_PLAYER = UUID.fromString("00000000-0000-0000-0000-0000000000aa");
    private static volatile Set<SlimefunItemId> cached;

    private WorldWearableEffectProof() {}

    public static Set<SlimefunItemId> verified(SlimefunApi api) {
        Set<SlimefunItemId> hit = cached;
        if (hit != null) {
            return hit;
        }
        synchronized (WorldWearableEffectProof.class) {
            if (cached != null) {
                return cached;
            }
            ToolWorldBindings.register(api);
            Set<SlimefunItemId> ids = new HashSet<>();
            for (var entry : JetpackSpec.all().entrySet()) {
                if (proveJetpack(entry.getKey(), entry.getValue().capacity())) {
                    ids.add(entry.getKey());
                }
            }
            for (var entry : JetBootsSpec.all().entrySet()) {
                if (proveJetBoots(entry.getKey(), entry.getValue().capacity())) {
                    ids.add(entry.getKey());
                }
            }
            int multiOrdinal = 0;
            for (SlimefunItemId id : MultiToolSpec.all().keySet()) {
                UUID player = new UUID(PROOF_PLAYER.getMostSignificantBits(), PROOF_PLAYER.getLeastSignificantBits() + multiOrdinal++);
                if (proveMultiTool(api, id, player)) {
                    ids.add(id);
                }
            }
            for (BackpackSpec spec : BackpackSpec.all().values()) {
                if (proveBackpack(api, spec.id())) {
                    ids.add(spec.id());
                }
            }
            if (proveBackpack(api, SlimefunItemId.parse("slimefun:ender_backpack"))) {
                ids.add(SlimefunItemId.parse("slimefun:ender_backpack"));
            }
            cached = Set.copyOf(ids);
            return cached;
        }
    }

    private static boolean proveJetpack(SlimefunItemId id, float capacity) {
        ItemCharge charge = new ItemCharge(capacity, capacity);
        return JetpackFlight.tryThrust(id, charge).isPresent();
    }

    private static boolean proveJetBoots(SlimefunItemId id, float capacity) {
        ItemCharge charge = new ItemCharge(capacity, capacity);
        return JetBootsFlight.tryThrust(id, charge).isPresent();
    }

    private static boolean proveMultiTool(SlimefunApi api, SlimefunItemId id, UUID player) {
        ItemUseContext context = new ItemUseContext(id, player, "proof", false, 0, 64, 0, null);
        if (!api.listeners().dispatchItemUse(context)) {
            return false;
        }
        return MultiToolBindings.mode(PROOF_PLAYER) != MultiToolSpec.Mode.PICKAXE;
    }

    private static boolean proveBackpack(SlimefunApi api, SlimefunItemId id) {
        ItemUseContext context = new ItemUseContext(id, PROOF_PLAYER, "proof", false, 0, 64, 0, null);
        if (!api.listeners().dispatchItemUse(context)) {
            return false;
        }
        UUID instance = UUID.fromString("00000000-0000-4000-8000-0000000000a1");
        BlockMenu menu = api.backpacks().openOrCreate(instance, id);
        return menu.size() > 0 && !menu.get(0).isEmpty();
    }

    static void clearCacheForTests() {
        cached = null;
    }
}