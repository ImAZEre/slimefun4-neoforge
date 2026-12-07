package io.github.imazere.slimefun.api.android;

/**
 * World side-effects for programmable android dig / move / farm / combat / fish / chop.
 *
 * <p>Unit tests use a recording stub; NeoForge bridges break blocks / relocate the machine BE /
 * hurt nearby entities / pull fish loot / chop logs.
 */
public interface AndroidWorldActor {
    record Pos(int x, int y, int z) {}

    /** Digs the block at {@code pos}. Returns {@code true} when something was broken. */
    boolean dig(Pos pos);

    /** Moves the android entity/BE from {@code from} to {@code to}. */
    boolean move(Pos from, Pos to);

    /** Harvests / replants a crop at {@code pos}. */
    boolean farm(Pos pos);

    /**
     * Attacks a nearby living entity matching {@code filter}.
     *
     * @param filter {@code MOBS}, {@code ANIMALS}, {@code ANIMALS_ADULT}, or {@code ALL}
     */
    default boolean attack(Pos origin, String filter) {
        return false;
    }

    /** Attempts a fishing catch near {@code pos} (water). */
    default boolean fish(Pos pos) {
        return false;
    }

    /** Chops a log / tree block at {@code pos}. */
    default boolean chop(Pos pos) {
        return dig(pos);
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
        };
    }
}
