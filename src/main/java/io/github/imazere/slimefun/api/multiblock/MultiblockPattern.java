package io.github.imazere.slimefun.api.multiblock;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Relative block layout for a multiblock. The trigger / click origin is always
 * {@link RelativeBlockPos#origin()}.
 */
public final class MultiblockPattern {
    private final Map<RelativeBlockPos, StructureBlockMatcher> parts;
    private final boolean rotatable;

    private MultiblockPattern(Map<RelativeBlockPos, StructureBlockMatcher> parts, boolean rotatable) {
        this.parts = parts;
        this.rotatable = rotatable;
        if (!parts.containsKey(RelativeBlockPos.origin())) {
            throw new IllegalStateException("Pattern must include the origin (0,0,0) trigger block");
        }
    }

    public static Builder builder() {
        return new Builder();
    }

    public Map<RelativeBlockPos, StructureBlockMatcher> parts() {
        return parts;
    }

    public boolean rotatable() {
        return rotatable;
    }

    public StructureBlockMatcher originMatcher() {
        return parts.get(RelativeBlockPos.origin());
    }

    public static final class Builder {
        private final Map<RelativeBlockPos, StructureBlockMatcher> parts = new LinkedHashMap<>();
        private boolean rotatable = true;

        public Builder origin(StructureBlockMatcher matcher) {
            parts.put(RelativeBlockPos.origin(), Objects.requireNonNull(matcher, "matcher"));
            return this;
        }

        public Builder at(int x, int y, int z, StructureBlockMatcher matcher) {
            RelativeBlockPos pos = RelativeBlockPos.of(x, y, z);
            if (parts.containsKey(pos)) {
                throw new IllegalStateException("Duplicate relative position " + pos);
            }
            parts.put(pos, Objects.requireNonNull(matcher, "matcher"));
            return this;
        }

        public Builder rotatable(boolean rotatable) {
            this.rotatable = rotatable;
            return this;
        }

        public MultiblockPattern build() {
            return new MultiblockPattern(Collections.unmodifiableMap(new LinkedHashMap<>(parts)), rotatable);
        }
    }
}
