package io.github.imazere.slimefun.api.android;

/**
 * World side-effects for programmable android dig / move / farm instructions.
 *
 * <p>Unit tests use a recording stub; NeoForge bridges break blocks / relocate the machine BE.
 */
public interface AndroidWorldActor {
    record Pos(int x, int y, int z) {}

    /** Digs the block at {@code pos}. Returns {@code true} when something was broken. */
    boolean dig(Pos pos);

    /** Moves the android entity/BE from {@code from} to {@code to}. */
    boolean move(Pos from, Pos to);

    /** Harvests / replants a crop at {@code pos}. */
    boolean farm(Pos pos);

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
