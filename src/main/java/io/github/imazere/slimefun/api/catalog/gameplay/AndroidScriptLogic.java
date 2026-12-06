package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import io.github.imazere.slimefun.api.android.AndroidInstruction;
import io.github.imazere.slimefun.api.android.AndroidScript;
import io.github.imazere.slimefun.api.android.AndroidType;
import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.tick.TickingMachine;

/**
 * Programmable android script runtime (logical).
 *
 * <p>Mirrors upstream BlockStorage script / index / fuel / paused fields. World dig/move/farm
 * actions are recorded as counters so unit tests and NeoForge bridges can deepen independently.
 */
public final class AndroidScriptLogic implements TickingMachine {
    public static final int FUEL_SLOT = 10;
    public static final int FUEL_PER_ACTION = 1;

    public enum Facing {
        NORTH,
        EAST,
        SOUTH,
        WEST;

        public Facing turnLeft() {
            return switch (this) {
                case NORTH -> WEST;
                case WEST -> SOUTH;
                case SOUTH -> EAST;
                case EAST -> NORTH;
            };
        }

        public Facing turnRight() {
            return switch (this) {
                case NORTH -> EAST;
                case EAST -> SOUTH;
                case SOUTH -> WEST;
                case WEST -> NORTH;
            };
        }
    }

    private final String name;
    private final AndroidType type;
    private final Supplier<Optional<BlockMenu>> menu;
    private AndroidScript script;
    private int index;
    private int fuel;
    private boolean paused;
    private Facing facing = Facing.NORTH;
    private int actions;
    private int moves;
    private int digs;
    private int farms;
    private int attacks;
    private int fishes;
    private int chops;
    private int interfaceOps;

    public AndroidScriptLogic(String name, AndroidType type, Supplier<Optional<BlockMenu>> menu) {
        this.name = Objects.requireNonNull(name, "name");
        this.type = Objects.requireNonNull(type, "type");
        this.menu = Objects.requireNonNull(menu, "menu");
        this.script = AndroidScript.defaultScript();
        this.index = 0;
        this.paused = true;
        this.fuel = 0;
    }

    public String name() {
        return name;
    }

    public AndroidType type() {
        return type;
    }

    public AndroidScript script() {
        return script;
    }

    public void setScript(String source) {
        this.script = AndroidScript.parse(source);
        this.index = 0;
    }

    public int index() {
        return index;
    }

    public int fuel() {
        return fuel;
    }

    public void setFuel(int fuel) {
        if (fuel < 0) {
            throw new IllegalArgumentException("fuel must be >= 0");
        }
        this.fuel = fuel;
    }

    public boolean paused() {
        return paused;
    }

    public void setPaused(boolean paused) {
        this.paused = paused;
    }

    public Facing facing() {
        return facing;
    }

    public int actions() {
        return actions;
    }

    public int moves() {
        return moves;
    }

    public int digs() {
        return digs;
    }

    public int farms() {
        return farms;
    }

    public int attacks() {
        return attacks;
    }

    public int fishes() {
        return fishes;
    }

    public int chops() {
        return chops;
    }

    public int interfaceOps() {
        return interfaceOps;
    }

    @Override
    public int tick() {
        if (paused) {
            return 0;
        }
        if (fuel <= 0 && !refuelFromMenu()) {
            return 0;
        }
        AndroidInstruction instruction = script.get(index);
        if (instruction == AndroidInstruction.START) {
            advance();
            return 1;
        }
        if (instruction == AndroidInstruction.REPEAT) {
            index = 0;
            return 1;
        }
        if (instruction == AndroidInstruction.WAIT) {
            consumeFuel();
            advance();
            return 1;
        }
        if (!type.allows(instruction.requiredType())) {
            advance();
            return 1;
        }
        execute(instruction);
        consumeFuel();
        advance();
        return 1;
    }

    private void execute(AndroidInstruction instruction) {
        actions++;
        switch (instruction) {
            case TURN_LEFT -> facing = facing.turnLeft();
            case TURN_RIGHT -> facing = facing.turnRight();
            case GO_FORWARD, GO_UP, GO_DOWN -> moves++;
            case DIG_UP, DIG_FORWARD, DIG_DOWN, MOVE_AND_DIG_UP, MOVE_AND_DIG_FORWARD, MOVE_AND_DIG_DOWN -> {
                digs++;
                if (instruction.name().startsWith("MOVE_AND_DIG")) {
                    moves++;
                }
            }
            case ATTACK_MOBS_ANIMALS, ATTACK_MOBS, ATTACK_ANIMALS, ATTACK_ANIMALS_ADULT -> attacks++;
            case FARM_FORWARD, FARM_DOWN, FARM_EXOTIC_FORWARD, FARM_EXOTIC_DOWN -> farms++;
            case CATCH_FISH -> fishes++;
            case CHOP_TREE -> chops++;
            case INTERFACE_ITEMS, INTERFACE_FUEL -> interfaceOps++;
            default -> {}
        }
    }

    private void advance() {
        index++;
        if (index >= script.length()) {
            index = 0;
        }
    }

    private void consumeFuel() {
        fuel = Math.max(0, fuel - FUEL_PER_ACTION);
    }

    private boolean refuelFromMenu() {
        Optional<BlockMenu> live = menu.get();
        if (live.isEmpty()) {
            return false;
        }
        BlockMenu blockMenu = live.get();
        LogicalItemStack stack = blockMenu.get(FUEL_SLOT);
        if (stack.isEmpty()) {
            return false;
        }
        int left = stack.count() - 1;
        blockMenu.set(FUEL_SLOT, left <= 0 ? LogicalItemStack.EMPTY : stack.withCount(left));
        // Upstream fuels vary; one solid fuel item grants a small run budget.
        fuel += 8;
        return true;
    }
}
