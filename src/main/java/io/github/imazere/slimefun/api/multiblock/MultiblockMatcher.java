package io.github.imazere.slimefun.api.multiblock;

import java.util.Objects;
import java.util.Optional;

/**
 * Matches {@link MultiblockPattern}s against a {@link StructureWorldView}.
 */
public final class MultiblockMatcher {
    private MultiblockMatcher() {}

    public static Optional<MatchedMultiblock> match(
            MultiblockDefinition definition, StructureWorldView world, int originX, int originY, int originZ) {
        Objects.requireNonNull(definition, "definition");
        Objects.requireNonNull(world, "world");
        MultiblockPattern pattern = definition.pattern();
        if (pattern.rotatable()) {
            for (StructureFacing facing : StructureFacing.values()) {
                if (matchesFacing(pattern, world, originX, originY, originZ, facing)) {
                    return Optional.of(new MatchedMultiblock(definition, originX, originY, originZ, facing));
                }
            }
            return Optional.empty();
        }
        if (matchesFacing(pattern, world, originX, originY, originZ, StructureFacing.NORTH)) {
            return Optional.of(
                    new MatchedMultiblock(definition, originX, originY, originZ, StructureFacing.NORTH));
        }
        return Optional.empty();
    }

    public static boolean matchesFacing(
            MultiblockPattern pattern,
            StructureWorldView world,
            int originX,
            int originY,
            int originZ,
            StructureFacing facing) {
        Objects.requireNonNull(pattern, "pattern");
        Objects.requireNonNull(world, "world");
        Objects.requireNonNull(facing, "facing");
        for (var entry : pattern.parts().entrySet()) {
            RelativeBlockPos rotated = entry.getKey().rotateY(facing);
            int x = originX + rotated.x();
            int y = originY + rotated.y();
            int z = originZ + rotated.z();
            Optional<String> id = world.blockIdAt(x, y, z);
            if (id.isEmpty() || !entry.getValue().matches(id.get())) {
                return false;
            }
        }
        return true;
    }
}
