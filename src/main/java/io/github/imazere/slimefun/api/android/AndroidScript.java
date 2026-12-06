package io.github.imazere.slimefun.api.android;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Parsed android instruction tape (upstream {@code START-…-REPEAT} source).
 */
public final class AndroidScript {
    public static final String DEFAULT_SOURCE = "START-TURN_LEFT-REPEAT";
    public static final int MAX_LENGTH = 54;

    private final String source;
    private final List<AndroidInstruction> instructions;

    private AndroidScript(String source, List<AndroidInstruction> instructions) {
        this.source = source;
        this.instructions = List.copyOf(instructions);
    }

    public static AndroidScript parse(String source) {
        Objects.requireNonNull(source, "source");
        String trimmed = source.trim();
        if (trimmed.isEmpty()) {
            trimmed = DEFAULT_SOURCE;
        }
        String[] parts = trimmed.split("-");
        if (parts.length > MAX_LENGTH) {
            throw new IllegalArgumentException("script exceeds max length " + MAX_LENGTH);
        }
        List<AndroidInstruction> parsed = new ArrayList<>(parts.length);
        for (String part : parts) {
            AndroidInstruction instruction = AndroidInstruction.parse(part)
                    .orElseThrow(() -> new IllegalArgumentException("Unknown instruction: " + part));
            parsed.add(instruction);
        }
        if (parsed.isEmpty() || parsed.getFirst() != AndroidInstruction.START) {
            throw new IllegalArgumentException("script must start with START");
        }
        if (parsed.getLast() != AndroidInstruction.REPEAT) {
            throw new IllegalArgumentException("script must end with REPEAT");
        }
        return new AndroidScript(trimmed, parsed);
    }

    public static AndroidScript defaultScript() {
        return parse(DEFAULT_SOURCE);
    }

    public String source() {
        return source;
    }

    public List<AndroidInstruction> instructions() {
        return Collections.unmodifiableList(instructions);
    }

    public int length() {
        return instructions.size();
    }

    public AndroidInstruction get(int index) {
        return instructions.get(index);
    }
}
