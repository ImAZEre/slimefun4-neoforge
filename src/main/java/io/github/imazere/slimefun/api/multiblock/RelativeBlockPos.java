package io.github.imazere.slimefun.api.multiblock;

/**
 * Block offset relative to a multiblock trigger / origin.
 */
public final class RelativeBlockPos {
    private final int x;
    private final int y;
    private final int z;

    public RelativeBlockPos(int x, int y, int z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public static RelativeBlockPos of(int x, int y, int z) {
        return new RelativeBlockPos(x, y, z);
    }

    public static RelativeBlockPos origin() {
        return new RelativeBlockPos(0, 0, 0);
    }

    public int x() {
        return x;
    }

    public int y() {
        return y;
    }

    public int z() {
        return z;
    }

    public RelativeBlockPos rotateY(StructureFacing facing) {
        return switch (facing) {
            case NORTH -> this;
            case EAST -> new RelativeBlockPos(-z, y, x);
            case SOUTH -> new RelativeBlockPos(-x, y, -z);
            case WEST -> new RelativeBlockPos(z, y, -x);
        };
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof RelativeBlockPos other)) {
            return false;
        }
        return x == other.x && y == other.y && z == other.z;
    }

    @Override
    public int hashCode() {
        int result = x;
        result = 31 * result + y;
        result = 31 * result + z;
        return result;
    }

    @Override
    public String toString() {
        return "(" + x + "," + y + "," + z + ")";
    }
}
