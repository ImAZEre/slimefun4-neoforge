package io.github.imazere.slimefun.api.multiblock;

import java.util.Objects;
import java.util.Optional;

import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Matches a world block by vanilla id and/or Slimefun item id.
 */
public final class StructureBlockMatcher {
    private final String vanillaBlockId;
    private final SlimefunItemId slimefunId;

    private StructureBlockMatcher(String vanillaBlockId, SlimefunItemId slimefunId) {
        this.vanillaBlockId = vanillaBlockId;
        this.slimefunId = slimefunId;
        if (vanillaBlockId == null && slimefunId == null) {
            throw new IllegalArgumentException("matcher needs vanilla and/or slimefun id");
        }
    }

    public static StructureBlockMatcher vanilla(String blockId) {
        Objects.requireNonNull(blockId, "blockId");
        String trimmed = blockId.trim();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException("blockId must not be blank");
        }
        return new StructureBlockMatcher(trimmed, null);
    }

    public static StructureBlockMatcher slimefun(SlimefunItemId id) {
        return new StructureBlockMatcher(null, Objects.requireNonNull(id, "id"));
    }

    public static StructureBlockMatcher either(SlimefunItemId slimefunId, String vanillaBlockId) {
        return new StructureBlockMatcher(
                Objects.requireNonNull(vanillaBlockId, "vanillaBlockId").trim(),
                Objects.requireNonNull(slimefunId, "slimefunId"));
    }

    public Optional<String> vanillaBlockId() {
        return Optional.ofNullable(vanillaBlockId);
    }

    public Optional<SlimefunItemId> slimefunId() {
        return Optional.ofNullable(slimefunId);
    }

    /**
     * @param worldBlockId opaque id from {@link StructureWorldView} (vanilla {@code ns:path}
     *     or Slimefun id string)
     */
    public boolean matches(String worldBlockId) {
        Objects.requireNonNull(worldBlockId, "worldBlockId");
        if (slimefunId != null && slimefunId.toString().equals(worldBlockId)) {
            return true;
        }
        return vanillaBlockId != null && vanillaBlockId.equals(worldBlockId);
    }

    @Override
    public String toString() {
        if (slimefunId != null && vanillaBlockId != null) {
            return "either(" + slimefunId + "|" + vanillaBlockId + ")";
        }
        return slimefunId != null ? slimefunId.toString() : vanillaBlockId;
    }
}
