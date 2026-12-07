package io.github.imazere.slimefun.api.catalog.gameplay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.android.AndroidFuelSource;
import io.github.imazere.slimefun.api.android.AndroidType;
import io.github.imazere.slimefun.api.android.AndroidWorldActor;
import io.github.imazere.slimefun.api.inventory.BlockMenu;
import io.github.imazere.slimefun.api.inventory.BlockMenuPreset;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;
import io.github.imazere.slimefun.api.inventory.MenuSlotRole;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

class AndroidScriptLogicTest {
    @Test
    void runsDefaultScriptTurningLeft() {
        SlimefunItemId id = SlimefunItemId.parse("slimefun:programmable_android");
        BlockMenu menu = new BlockMenu(BlockMenuPreset.builder(id)
                .title("Android")
                .rows(3)
                .slot(10, MenuSlotRole.INPUT)
                .build());
        menu.set(10, LogicalItemStack.ofVanilla("minecraft:coal", 2));

        AndroidScriptLogic logic =
                new AndroidScriptLogic("programmable_android", AndroidType.NONE, () -> Optional.of(menu));
        logic.setPaused(false);
        logic.setFuel(0);

        assertEquals(AndroidScriptLogic.Facing.NORTH, logic.facing());
        assertEquals(AndroidFuelSource.SOLID, logic.fuelSource());
        assertTrue(logic.tick() > 0);
        assertTrue(logic.tick() > 0);
        assertTrue(logic.actions() >= 1);
        assertEquals(AndroidScriptLogic.Facing.WEST, logic.facing());
        assertTrue(logic.fuelsConsumed() >= 1);
        assertTrue(logic.fuel() < 8);
    }

    @Test
    void minerDigInstructionIncrementsDigs() {
        SlimefunItemId id = SlimefunItemId.parse("slimefun:programmable_android_miner");
        BlockMenu menu = new BlockMenu(BlockMenuPreset.builder(id)
                .title("Miner")
                .rows(3)
                .slot(10, MenuSlotRole.INPUT)
                .build());
        AndroidScriptLogic logic =
                new AndroidScriptLogic("miner", AndroidType.MINER, () -> Optional.of(menu));
        logic.setScript("START-DIG_FORWARD-REPEAT");
        logic.setPaused(false);
        logic.setFuel(10);

        for (int i = 0; i < 5; i++) {
            logic.tick();
        }
        assertTrue(logic.digs() >= 1);
    }

    @Test
    void refusesWrongFuelForTier() {
        SlimefunItemId id = SlimefunItemId.parse("slimefun:programmable_android");
        BlockMenu menu = new BlockMenu(BlockMenuPreset.builder(id)
                .title("Android")
                .rows(3)
                .slot(10, MenuSlotRole.INPUT)
                .outputSlots(14)
                .build());
        menu.set(10, LogicalItemStack.ofSlimefun(SlimefunItemId.parse("slimefun:uranium"), 1));
        AndroidScriptLogic logic =
                new AndroidScriptLogic("android", AndroidType.NONE, 1, () -> Optional.of(menu));
        logic.setPaused(false);
        logic.setFuel(0);
        assertEquals(0, logic.tick());
        assertEquals(0, logic.fuelsConsumed());
        assertFalse(menu.get(10).isEmpty());
    }

    @Test
    void liquidFuelGrantsFiveHundredAndReturnsBucket() {
        SlimefunItemId id = SlimefunItemId.parse("slimefun:programmable_android_2");
        BlockMenu menu = new BlockMenu(BlockMenuPreset.builder(id)
                .title("Android")
                .rows(3)
                .slot(10, MenuSlotRole.INPUT)
                .outputSlots(14, 15)
                .build());
        menu.set(
                10,
                LogicalItemStack.ofSlimefun(SlimefunItemId.parse("slimefun:bucket_of_fuel"), 1));
        AndroidScriptLogic logic =
                new AndroidScriptLogic("android2", AndroidType.NONE, 2, () -> Optional.of(menu));
        logic.setPaused(false);
        logic.setFuel(0);
        assertTrue(logic.tick() > 0); // START
        assertEquals(500, logic.fuel());
        assertTrue(menu.get(10).isEmpty());
        assertEquals("minecraft:bucket", menu.get(14).vanillaItemId().orElse(""));
        assertTrue(logic.tick() > 0); // TURN_LEFT
        assertEquals(499, logic.fuel());
    }

    @Test
    void moveOnlyUpdatesPositionOnSuccess() {
        AtomicBoolean allowMove = new AtomicBoolean(false);
        AndroidWorldActor actor = new AndroidWorldActor() {
            @Override
            public boolean dig(Pos pos) {
                return false;
            }

            @Override
            public boolean move(Pos from, Pos to) {
                return allowMove.get();
            }

            @Override
            public boolean farm(Pos pos) {
                return false;
            }
        };
        SlimefunItemId id = SlimefunItemId.parse("slimefun:programmable_android");
        BlockMenu menu = new BlockMenu(BlockMenuPreset.builder(id)
                .title("Android")
                .rows(3)
                .slot(10, MenuSlotRole.INPUT)
                .build());
        AndroidScriptLogic logic = new AndroidScriptLogic(
                "android", AndroidType.NONE, 1, () -> Optional.of(menu), actor, 0, 64, 0);
        logic.setScript("START-GO_FORWARD-REPEAT");
        logic.setPaused(false);
        logic.setFuel(10);
        logic.tick(); // START
        logic.tick(); // GO_FORWARD blocked
        assertEquals(0, logic.worldX());
        assertEquals(0, logic.worldZ());
        assertEquals(0, logic.worldMoveHits());
        allowMove.set(true);
        logic.tick(); // REPEAT → index 0
        logic.tick(); // START
        logic.tick(); // GO_FORWARD ok (NORTH ⇒ z-1)
        assertEquals(0, logic.worldX());
        assertEquals(-1, logic.worldZ());
        assertEquals(1, logic.worldMoveHits());
    }

    @Test
    void attackFishChopOpcodesHitWorldActor() {
        AtomicInteger attacks = new AtomicInteger();
        AtomicInteger fishes = new AtomicInteger();
        AtomicInteger chopsLeft = new AtomicInteger(2);
        AndroidWorldActor actor = new AndroidWorldActor() {
            @Override
            public boolean dig(Pos pos) {
                return false;
            }

            @Override
            public boolean move(Pos from, Pos to) {
                return false;
            }

            @Override
            public boolean farm(Pos pos) {
                return false;
            }

            @Override
            public boolean attack(
                    Pos origin, int facingDx, int facingDz, String filter, float damage, double radius) {
                attacks.incrementAndGet();
                assertEquals(4.0f, damage, 0.01f);
                assertEquals(5.0d, radius, 0.01d);
                assertEquals("MOBS", filter);
                return true;
            }

            @Override
            public boolean fish(Pos pos, int tier, Consumer<LogicalItemStack> lootSink) {
                fishes.incrementAndGet();
                lootSink.accept(LogicalItemStack.ofVanilla("minecraft:cod", 1));
                return true;
            }

            @Override
            public boolean chopTree(Pos androidPos, int facingDx, int facingDz) {
                if (chopsLeft.get() > 0) {
                    chopsLeft.decrementAndGet();
                    return false;
                }
                return true;
            }
        };

        BlockMenu menu = new BlockMenu(BlockMenuPreset.builder(
                        SlimefunItemId.parse("slimefun:programmable_android_butcher"))
                .title("Butcher")
                .rows(3)
                .slot(10, MenuSlotRole.INPUT)
                .outputSlots(14)
                .build());
        AndroidScriptLogic fighter = new AndroidScriptLogic(
                "butcher", AndroidType.FIGHTER, 1, () -> Optional.of(menu), actor, 0, 64, 0);
        fighter.setScript("START-ATTACK_MOBS-REPEAT");
        fighter.setPaused(false);
        fighter.setFuel(5);
        fighter.tick();
        fighter.tick();
        assertEquals(1, attacks.get());
        assertEquals(1, fighter.worldAttackHits());

        AndroidScriptLogic fisher = new AndroidScriptLogic(
                "fisher", AndroidType.FISHERMAN, 1, () -> Optional.of(menu), actor, 0, 64, 0);
        fisher.setScript("START-CATCH_FISH-REPEAT");
        fisher.setPaused(false);
        fisher.setFuel(5);
        fisher.tick();
        fisher.tick();
        assertEquals(1, fishes.get());
        assertEquals(1, fisher.worldFishHits());
        assertEquals("minecraft:cod", menu.get(14).vanillaItemId().orElse(""));

        AndroidScriptLogic wood = new AndroidScriptLogic(
                "wood", AndroidType.WOODCUTTER, 1, () -> Optional.of(menu), actor, 0, 64, 0);
        wood.setScript("START-CHOP_TREE-REPEAT");
        wood.setPaused(false);
        wood.setFuel(10);
        wood.tick(); // START → index 1 (CHOP_TREE)
        assertEquals(1, wood.index());
        wood.tick(); // still chopping
        assertEquals(1, wood.index());
        assertEquals(1, wood.worldChopHits());
        wood.tick(); // still chopping
        assertEquals(1, wood.index());
        assertEquals(2, wood.worldChopHits());
        wood.tick(); // finished → advance to REPEAT
        assertEquals(2, wood.index());
    }

    @Test
    void empoweredButcherDealsTwentyDamage() {
        AtomicInteger seen = new AtomicInteger();
        AndroidWorldActor actor = new AndroidWorldActor() {
            @Override
            public boolean dig(Pos pos) {
                return false;
            }

            @Override
            public boolean move(Pos from, Pos to) {
                return false;
            }

            @Override
            public boolean farm(Pos pos) {
                return false;
            }

            @Override
            public boolean attack(
                    Pos origin, int facingDx, int facingDz, String filter, float damage, double radius) {
                seen.set((int) damage);
                assertEquals(7.0d, radius, 0.01d);
                return true;
            }
        };
        BlockMenu menu = new BlockMenu(BlockMenuPreset.builder(
                        SlimefunItemId.parse("slimefun:programmable_android_3_butcher"))
                .title("Butcher")
                .rows(3)
                .slot(10, MenuSlotRole.INPUT)
                .build());
        AndroidScriptLogic logic = new AndroidScriptLogic(
                "t3", AndroidType.FIGHTER, 3, () -> Optional.of(menu), actor, 0, 64, 0);
        logic.setScript("START-ATTACK_MOBS_ANIMALS-REPEAT");
        logic.setPaused(false);
        logic.setFuel(5);
        logic.tick();
        logic.tick();
        assertEquals(20, seen.get());
        assertEquals(20.0f, logic.attackDamage(), 0.01f);
    }
}
