package io.github.imazere.slimefun.api.android;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Logical script editor for programmable androids (upstream ChestMenu instruction picker).
 *
 * <p>Scripts always start with {@link AndroidInstruction#START} and end with
 * {@link AndroidInstruction#REPEAT}. Middle instructions are appended / popped via UI actions.
 */
public final class AndroidScriptEditor {
    private final List<AndroidInstruction> middle = new ArrayList<>();

    public AndroidScriptEditor() {}

    public AndroidScriptEditor(AndroidScript script) {
        Objects.requireNonNull(script, "script");
        List<AndroidInstruction> instructions = script.instructions();
        if (instructions.size() >= 2) {
            for (int i = 1; i < instructions.size() - 1; i++) {
                middle.add(instructions.get(i));
            }
        }
    }

    public boolean append(AndroidInstruction instruction) {
        Objects.requireNonNull(instruction, "instruction");
        if (instruction == AndroidInstruction.START || instruction == AndroidInstruction.REPEAT) {
            return false;
        }
        if (middle.size() + 2 >= AndroidScript.MAX_LENGTH) {
            return false;
        }
        middle.add(instruction);
        return true;
    }

    public boolean popLast() {
        if (middle.isEmpty()) {
            return false;
        }
        middle.remove(middle.size() - 1);
        return true;
    }

    public void clearMiddle() {
        middle.clear();
    }

    public List<AndroidInstruction> middle() {
        return List.copyOf(middle);
    }

    public AndroidScript build() {
        StringBuilder sb = new StringBuilder("START");
        for (AndroidInstruction instruction : middle) {
            sb.append('-').append(instruction.name());
        }
        sb.append("-REPEAT");
        return AndroidScript.parse(sb.toString());
    }

    public String source() {
        return build().source();
    }
}
