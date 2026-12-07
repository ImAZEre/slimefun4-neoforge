package io.github.imazere.slimefun.api.android;

import java.util.Optional;
import java.util.function.Consumer;

import io.github.imazere.slimefun.api.inventory.LogicalItemStack;

/**
 * World side-effects for programmable android dig / move / farm / combat / fish / chop /
 * interface transfer.
 *
 * <p>Unit tests use a recording stub; NeoForge bridges break blocks / relocate the machine BE /
 * hurt nearby entities / pull fish loot / chop log veins / talk to android interfaces.
 */
public interface AndroidWorldActor {
    record Pos(int x, int y, int z) {}

    /** Digs the block at {@code pos}. Returns {@code true} when something was broken. */
    boolean dig(Pos pos);

    /**
     * Moves the android entity/BE from {@code from} to {@code to}.
     *
     * @return {@code true} only when the relocation succeeded (dest was empty / in-bounds)
     */
    boolean move(Pos from, Pos to);

    /** Harvests / replants a crop at {@code pos}. */
    boolean farm(Pos pos);

    /** Harvests a crop; {@code exotic} allows ExoticGarden-style plants when supported. */
    default boolean farm(Pos pos, boolean exotic) {
        return farm(pos);
    }

    /**
     * Attacks a nearby living entity matching {@code filter}, constrained to {@code facing}.
     *
     * @param filter {@code MOBS}, {@code ANIMALS}, {@code ANIMALS_ADULT}, or {@code ALL}
     * @param facingDx / facingDz cardinal facing used for the forward half-space test
     * @param damage attack damage (upstream: {@code tier >= 3 ? 20 : 4 * tier})
     * @param radius search radius (upstream: {@code 4 + tier})
     */
    default boolean attack(
            Pos origin, int facingDx, int facingDz, String filter, float damage, double radius) {
        return attack(origin, filter);
    }

    /** Convenience overload using radius {@code 4}. */
    default boolean attack(Pos origin, int facingDx, int facingDz, String filter, float damage) {
        return attack(origin, facingDx, facingDz, filter, damage, 4.0d);
    }

    /**
     * @deprecated prefer {@link #attack(Pos, int, int, String, float)}
     */
    @Deprecated
    default boolean attack(Pos origin, String filter) {
        return false;
    }

    /**
     * Attempts a fishing catch below {@code pos}. On success, may invoke {@code lootSink} with the
     * caught stack (upstream pushes into android output slots).
     *
     * @param tier android tier (catch chance {@code 10 * tier}%)
     */
    default boolean fish(Pos pos, int tier, Consumer<LogicalItemStack> lootSink) {
        return fish(pos);
    }

    /** @deprecated prefer {@link #fish(Pos, int, Consumer)} */
    @Deprecated
    default boolean fish(Pos pos) {
        return false;
    }

    /**
     * Chops one log from the tree ahead of the android (upstream vein, top-down).
     *
     * @return {@code true} when finished (no more logs / nothing to chop) so the script may
     *     advance; {@code false} when a log was broken and chopping should continue next tick
     */
    default boolean chopTree(Pos androidPos, int facingDx, int facingDz) {
        return chop(new Pos(androidPos.x() + facingDx, androidPos.y(), androidPos.z() + facingDz));
    }

    /** @deprecated prefer {@link #chopTree(Pos, int, int)} */
    @Deprecated
    default boolean chop(Pos pos) {
        return dig(pos);
    }

    /** Pushes android inventory items into a facing {@code android_interface_items}. */
    default boolean depositItems(Pos interfacePos) {
        return false;
    }

    /** Pulls fuel items from a facing {@code android_interface_fuel} into the android fuel slot. */
    default boolean pullFuel(Pos interfacePos) {
        return false;
    }

    /** Optional catch sample used by pure-logic tests. */
    default Optional<LogicalItemStack> sampleFishLoot(int tier) {
        return Optional.empty();
    }

    /** No-op actor used when world actions are unavailable. */
    static AndroidWorldActor noop() {
        return new AndroidWorldActor() {
            @Override
            public boolean dig(Pos pos) {
                return false;
            }

            @Override
            public boolean move(Pos from, Pos to) {
                return false;
            }

            @Override
            public boolean farm(Pos pos) {
                return false;
            }

            @Override
            public boolean chopTree(Pos androidPos, int facingDx, int facingDz) {
                // Nothing to chop ⇒ finished (allow script advance), matching upstream empty case.
                return true;
            }
        };
    }
}
