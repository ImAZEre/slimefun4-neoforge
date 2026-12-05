package io.github.imazere.slimefun.api.multiblock;

import java.util.Objects;

/**
 * A successfully matched multiblock instance in the world.
 */
public final class MatchedMultiblock {
    private final MultiblockDefinition definition;
    private final int originX;
    private final int originY;
    private final int originZ;
    private final StructureFacing facing;

    public MatchedMultiblock(
            MultiblockDefinition definition,
            int originX,
            int originY,
            int originZ,
            StructureFacing facing) {
        this.definition = Objects.requireNonNull(definition, "definition");
        this.originX = originX;
        this.originY = originY;
        this.originZ = originZ;
        this.facing = Objects.requireNonNull(facing, "facing");
    }

    public MultiblockDefinition definition() {
        return definition;
    }

    public int originX() {
        return originX;
    }

    public int originY() {
        return originY;
    }

    public int originZ() {
        return originZ;
    }

    public StructureFacing facing() {
        return facing;
    }
}
