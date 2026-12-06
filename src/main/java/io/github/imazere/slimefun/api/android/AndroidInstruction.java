package io.github.imazere.slimefun.api.android;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Upstream {@code Instruction} enum subset used by programmable android scripts.
 */
public enum AndroidInstruction {
    START(AndroidType.NONE),
    REPEAT(AndroidType.NONE),
    WAIT(AndroidType.NONE),
    GO_FORWARD(AndroidType.NON_FIGHTER),
    GO_UP(AndroidType.NON_FIGHTER),
    GO_DOWN(AndroidType.NON_FIGHTER),
    TURN_LEFT(AndroidType.NONE),
    TURN_RIGHT(AndroidType.NONE),
    DIG_UP(AndroidType.MINER),
    DIG_FORWARD(AndroidType.MINER),
    DIG_DOWN(AndroidType.MINER),
    MOVE_AND_DIG_UP(AndroidType.MINER),
    MOVE_AND_DIG_FORWARD(AndroidType.MINER),
    MOVE_AND_DIG_DOWN(AndroidType.MINER),
    ATTACK_MOBS_ANIMALS(AndroidType.FIGHTER),
    ATTACK_MOBS(AndroidType.FIGHTER),
    ATTACK_ANIMALS(AndroidType.FIGHTER),
    ATTACK_ANIMALS_ADULT(AndroidType.FIGHTER),
    CHOP_TREE(AndroidType.WOODCUTTER),
    CATCH_FISH(AndroidType.FISHERMAN),
    FARM_FORWARD(AndroidType.FARMER),
    FARM_DOWN(AndroidType.FARMER),
    FARM_EXOTIC_FORWARD(AndroidType.ADVANCED_FARMER),
    FARM_EXOTIC_DOWN(AndroidType.ADVANCED_FARMER),
    INTERFACE_ITEMS(AndroidType.NONE),
    INTERFACE_FUEL(AndroidType.NONE);

    private static final Map<String, AndroidInstruction> BY_NAME = new HashMap<>();

    static {
        for (AndroidInstruction instruction : values()) {
            BY_NAME.put(instruction.name(), instruction);
        }
    }

    private final AndroidType requiredType;

    AndroidInstruction(AndroidType requiredType) {
        this.requiredType = requiredType;
    }

    public AndroidType requiredType() {
        return requiredType;
    }

    public static Optional<AndroidInstruction> parse(String name) {
        if (name == null || name.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(BY_NAME.get(name.trim().toUpperCase()));
    }
}
