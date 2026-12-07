package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import io.github.imazere.slimefun.api.android.AndroidInstruction;
import io.github.imazere.slimefun.api.android.AndroidScript;
import io.github.imazere.slimefun.api.android.AndroidScriptEditor;
import io.github.imazere.slimefun.api.android.AndroidType;
import io.github.imazere.slimefun.api.android.AndroidWorldActor;
import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.tick.TickingMachine;

/**
 * Programmable android script runtime.
 *
 * <p>Mirrors upstream BlockStorage script / index / fuel / paused fields. Dig/move/farm call into
 * an optional {@link AndroidWorldActor}; counters remain for tests when the actor is a no-op.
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

        public int dx() {
            return switch (this) {
                case EAST -> 1;
                case WEST -> -1;
                default -> 0;
            };
        }

        public int dz() {
            return switch (this) {
                case SOUTH -> 1;
                case NORTH -> -1;
                default -> 0;
            };
        }
    }

    private final String name;
    private final AndroidType type;
    private final Supplier<Optional<BlockMenu>> menu;
    private AndroidWorldActor worldActor;
    private AndroidScript script;
    private int index;
    private int fuel;
    private boolean paused;
    private Facing facing = Facing.NORTH;
    private int worldX;
    private int worldY;
    private int worldZ;
    private int actions;
    private int moves;
    private int digs;
    private int farms;
    private int attacks;
    private int fishes;
    private int chops;
    private int interfaceOps;
    private int worldDigHits;
    private int worldMoveHits;
    private int worldFarmHits;

    public AndroidScriptLogic(String name, AndroidType type, Supplier<Optional<BlockMenu>> menu) {
        this(name, type, menu, AndroidWorldActor.noop(), 0, 64, 0);
    }

    public AndroidScriptLogic(
            String name,
            AndroidType type,
            Supplier<Optional<BlockMenu>> menu,
            AndroidWorldActor worldActor,
            int worldX,
            int worldY,
            int worldZ) {
        this.name = Objects.requireNonNull(name, "name");
        this.type = Objects.requireNonNull(type, "type");
        this.menu = Objects.requireNonNull(menu, "menu");
        this.worldActor = Objects.requireNonNull(worldActor, "worldActor");
        this.script = AndroidScript.defaultScript();
        this.index = 0;
        this.paused = true;
        this.fuel = 0;
        this.worldX = worldX;
        this.worldY = worldY;
        this.worldZ = worldZ;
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

    public void applyEditor(AndroidScriptEditor editor) {
        Objects.requireNonNull(editor, "editor");
        this.script = editor.build();
        this.index = 0;
    }

    public void setWorldActor(AndroidWorldActor worldActor) {
        this.worldActor = Objects.requireNonNull(worldActor, "worldActor");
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

    public int worldX() {
        return worldX;
    }

    public int worldY() {
        return worldY;
    }

    public int worldZ() {
        return worldZ;
    }

    public void setWorldPos(int x, int y, int z) {
        this.worldX = x;
        this.worldY = y;
        this.worldZ = z;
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

    public int worldDigHits() {
        return worldDigHits;
    }

    public int worldMoveHits() {
        return worldMoveHits;
    }

    public int worldFarmHits() {
        return worldFarmHits;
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
            case GO_FORWARD -> moveBy(facing.dx(), 0, facing.dz());
            case GO_UP -> moveBy(0, 1, 0);
            case GO_DOWN -> moveBy(0, -1, 0);
            case DIG_UP -> digAt(worldX, worldY + 1, worldZ);
            case DIG_FORWARD -> digAt(worldX + facing.dx(), worldY, worldZ + facing.dz());
            case DIG_DOWN -> digAt(worldX, worldY - 1, worldZ);
            case MOVE_AND_DIG_UP -> {
                digAt(worldX, worldY + 1, worldZ);
                moveBy(0, 1, 0);
            }
            case MOVE_AND_DIG_FORWARD -> {
                digAt(worldX + facing.dx(), worldY, worldZ + facing.dz());
                moveBy(facing.dx(), 0, facing.dz());
            }
            case MOVE_AND_DIG_DOWN -> {
                digAt(worldX, worldY - 1, worldZ);
                moveBy(0, -1, 0);
            }
            case ATTACK_MOBS_ANIMALS -> attackNearby("ALL");
            case ATTACK_MOBS -> attackNearby("MOBS");
            case ATTACK_ANIMALS -> attackNearby("ANIMALS");
            case ATTACK_ANIMALS_ADULT -> attackNearby("ANIMALS_ADULT");
            case FARM_FORWARD -> farmAt(worldX + facing.dx(), worldY, worldZ + facing.dz());
            case FARM_DOWN -> farmAt(worldX, worldY - 1, worldZ);
            case FARM_EXOTIC_FORWARD -> farmAt(worldX + facing.dx(), worldY, worldZ + facing.dz());
            case FARM_EXOTIC_DOWN -> farmAt(worldX, worldY - 1, worldZ);
            case CATCH_FISH -> fishNearby();
            case CHOP_TREE -> chopNearby();
            case INTERFACE_ITEMS, INTERFACE_FUEL -> interfaceOps++;
            default -> {}
        }
    }

    private void attackNearby(String filter) {
        attacks++;
        worldActor.attack(new AndroidWorldActor.Pos(worldX, worldY, worldZ), filter);
    }

    private void fishNearby() {
        fishes++;
        worldActor.fish(new AndroidWorldActor.Pos(worldX, worldY, worldZ));
    }

    private void chopNearby() {
        chops++;
        if (worldActor.chop(new AndroidWorldActor.Pos(
                worldX + facing.dx(), worldY, worldZ + facing.dz()))) {
            worldDigHits++;
        }
    }

    private void digAt(int x, int y, int z) {
        digs++;
        if (worldActor.dig(new AndroidWorldActor.Pos(x, y, z))) {
            worldDigHits++;
        }
    }

    private void farmAt(int x, int y, int z) {
        farms++;
        if (worldActor.farm(new AndroidWorldActor.Pos(x, y, z))) {
            worldFarmHits++;
        }
    }

    private void moveBy(int dx, int dy, int dz) {
        moves++;
        AndroidWorldActor.Pos from = new AndroidWorldActor.Pos(worldX, worldY, worldZ);
        AndroidWorldActor.Pos to = new AndroidWorldActor.Pos(worldX + dx, worldY + dy, worldZ + dz);
        if (worldActor.move(from, to)) {
            worldMoveHits++;
        }
        worldX = to.x();
        worldY = to.y();
        worldZ = to.z();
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
