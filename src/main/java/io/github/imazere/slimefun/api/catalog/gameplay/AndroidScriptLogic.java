package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.Supplier;

import io.github.imazere.slimefun.api.android.AndroidFuelCatalog;
import io.github.imazere.slimefun.api.android.AndroidFuelSource;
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
 * <p>Mirrors upstream BlockStorage script / index / fuel / paused fields plus tiered fuel tables,
 * facing-constrained attack, fish loot chance, vein chop (hold index until done), and interface
 * fuel/item opcodes.
 */
public final class AndroidScriptLogic implements TickingMachine {
    /** First INPUT slot on the NeoForge 3-row android menu (upstream uses chest slot 43). */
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
    private final int tier;
    private final AndroidFuelSource fuelSource;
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
    private int worldAttackHits;
    private int worldFishHits;
    private int worldChopHits;
    private int fuelsConsumed;

    public AndroidScriptLogic(String name, AndroidType type, Supplier<Optional<BlockMenu>> menu) {
        this(name, type, 1, menu, AndroidWorldActor.noop(), 0, 64, 0);
    }

    public AndroidScriptLogic(
            String name, AndroidType type, int tier, Supplier<Optional<BlockMenu>> menu) {
        this(name, type, tier, menu, AndroidWorldActor.noop(), 0, 64, 0);
    }

    public AndroidScriptLogic(
            String name,
            AndroidType type,
            Supplier<Optional<BlockMenu>> menu,
            AndroidWorldActor worldActor,
            int worldX,
            int worldY,
            int worldZ) {
        this(name, type, 1, menu, worldActor, worldX, worldY, worldZ);
    }

    public AndroidScriptLogic(
            String name,
            AndroidType type,
            int tier,
            Supplier<Optional<BlockMenu>> menu,
            AndroidWorldActor worldActor,
            int worldX,
            int worldY,
            int worldZ) {
        this.name = Objects.requireNonNull(name, "name");
        this.type = Objects.requireNonNull(type, "type");
        if (tier < 1 || tier > 3) {
            throw new IllegalArgumentException("tier must be 1..3");
        }
        this.tier = tier;
        this.fuelSource = AndroidFuelSource.forTier(tier);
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

    public int tier() {
        return tier;
    }

    public AndroidFuelSource fuelSource() {
        return fuelSource;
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

    public void setFacing(Facing facing) {
        this.facing = Objects.requireNonNull(facing, "facing");
    }

    public void setIndex(int index) {
        if (index < 0) {
            throw new IllegalArgumentException("index must be >= 0");
        }
        this.index = index % Math.max(1, script.length());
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

    public int worldAttackHits() {
        return worldAttackHits;
    }

    public int worldFishHits() {
        return worldFishHits;
    }

    public int worldChopHits() {
        return worldChopHits;
    }

    public int fuelsConsumed() {
        return fuelsConsumed;
    }

    /** Upstream butcher damage: tier 3 = 20, else {@code 4 * tier}. */
    public float attackDamage() {
        return tier >= 3 ? 20.0f : 4.0f * tier;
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
        boolean advance = execute(instruction);
        consumeFuel();
        if (advance) {
            advance();
        }
        return 1;
    }

    /** @return {@code true} when the script index should advance */
    private boolean execute(AndroidInstruction instruction) {
        actions++;
        return switch (instruction) {
            case TURN_LEFT -> {
                facing = facing.turnLeft();
                yield true;
            }
            case TURN_RIGHT -> {
                facing = facing.turnRight();
                yield true;
            }
            case GO_FORWARD -> {
                moveBy(facing.dx(), 0, facing.dz());
                yield true;
            }
            case GO_UP -> {
                moveBy(0, 1, 0);
                yield true;
            }
            case GO_DOWN -> {
                moveBy(0, -1, 0);
                yield true;
            }
            case DIG_UP -> {
                digAt(worldX, worldY + 1, worldZ);
                yield true;
            }
            case DIG_FORWARD -> {
                digAt(worldX + facing.dx(), worldY, worldZ + facing.dz());
                yield true;
            }
            case DIG_DOWN -> {
                digAt(worldX, worldY - 1, worldZ);
                yield true;
            }
            case MOVE_AND_DIG_UP -> {
                digAt(worldX, worldY + 1, worldZ);
                moveBy(0, 1, 0);
                yield true;
            }
            case MOVE_AND_DIG_FORWARD -> {
                digAt(worldX + facing.dx(), worldY, worldZ + facing.dz());
                moveBy(facing.dx(), 0, facing.dz());
                yield true;
            }
            case MOVE_AND_DIG_DOWN -> {
                digAt(worldX, worldY - 1, worldZ);
                moveBy(0, -1, 0);
                yield true;
            }
            case ATTACK_MOBS_ANIMALS -> {
                attackNearby("ALL");
                yield true;
            }
            case ATTACK_MOBS -> {
                attackNearby("MOBS");
                yield true;
            }
            case ATTACK_ANIMALS -> {
                attackNearby("ANIMALS");
                yield true;
            }
            case ATTACK_ANIMALS_ADULT -> {
                attackNearby("ANIMALS_ADULT");
                yield true;
            }
            case FARM_FORWARD -> {
                farmAt(worldX + facing.dx(), worldY, worldZ + facing.dz(), false);
                yield true;
            }
            case FARM_DOWN -> {
                farmAt(worldX, worldY - 1, worldZ, false);
                yield true;
            }
            case FARM_EXOTIC_FORWARD -> {
                farmAt(worldX + facing.dx(), worldY, worldZ + facing.dz(), true);
                yield true;
            }
            case FARM_EXOTIC_DOWN -> {
                farmAt(worldX, worldY - 1, worldZ, true);
                yield true;
            }
            case CATCH_FISH -> {
                fishNearby();
                yield true;
            }
            case CHOP_TREE -> chopNearby();
            case INTERFACE_ITEMS -> {
                interfaceOps++;
                worldActor.depositItems(
                        new AndroidWorldActor.Pos(
                                worldX + facing.dx(), worldY, worldZ + facing.dz()));
                yield true;
            }
            case INTERFACE_FUEL -> {
                interfaceOps++;
                worldActor.pullFuel(
                        new AndroidWorldActor.Pos(
                                worldX + facing.dx(), worldY, worldZ + facing.dz()));
                yield true;
            }
            default -> true;
        };
    }

    private void attackNearby(String filter) {
        attacks++;
        if (worldActor.attack(
                new AndroidWorldActor.Pos(worldX, worldY, worldZ),
                facing.dx(),
                facing.dz(),
                filter,
                attackDamage(),
                4.0d + tier)) {
            worldAttackHits++;
        }
    }

    private void fishNearby() {
        fishes++;
        boolean caught = worldActor.fish(
                new AndroidWorldActor.Pos(worldX, worldY, worldZ),
                tier,
                loot -> menu.get().ifPresent(m -> m.pushOutput(loot)));
        if (caught) {
            worldFishHits++;
        }
    }

    /**
     * @return {@code true} when chopping is finished and the script may advance (upstream
     *     {@code chopTree} contract)
     */
    private boolean chopNearby() {
        chops++;
        boolean finished = worldActor.chopTree(
                new AndroidWorldActor.Pos(worldX, worldY, worldZ), facing.dx(), facing.dz());
        if (!finished) {
            worldChopHits++;
            worldDigHits++;
        }
        return finished;
    }

    private void digAt(int x, int y, int z) {
        digs++;
        if (worldActor.dig(new AndroidWorldActor.Pos(x, y, z))) {
            worldDigHits++;
        }
    }

    private void farmAt(int x, int y, int z, boolean exotic) {
        farms++;
        if (worldActor.farm(new AndroidWorldActor.Pos(x, y, z), exotic)) {
            worldFarmHits++;
        }
    }

    private void moveBy(int dx, int dy, int dz) {
        moves++;
        AndroidWorldActor.Pos from = new AndroidWorldActor.Pos(worldX, worldY, worldZ);
        AndroidWorldActor.Pos to = new AndroidWorldActor.Pos(worldX + dx, worldY + dy, worldZ + dz);
        if (worldActor.move(from, to)) {
            worldMoveHits++;
            worldX = to.x();
            worldY = to.y();
            worldZ = to.z();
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
        OptionalInt ticks = AndroidFuelCatalog.ticksFor(fuelSource, stack);
        if (ticks.isEmpty()) {
            return false;
        }
        int left = stack.count() - 1;
        blockMenu.set(FUEL_SLOT, left <= 0 ? LogicalItemStack.EMPTY : stack.withCount(left));
        if (fuelSource == AndroidFuelSource.LIQUID) {
            blockMenu.pushOutput(LogicalItemStack.ofVanilla("minecraft:bucket", 1));
        }
        fuel += ticks.getAsInt();
        fuelsConsumed++;
        return true;
    }
}
