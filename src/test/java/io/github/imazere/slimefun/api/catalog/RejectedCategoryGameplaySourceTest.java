package io.github.imazere.slimefun.api.catalog;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.catalog.gameplay.BackpackSpec;
import io.github.imazere.slimefun.api.catalog.gameplay.BarterDropBindings;
import io.github.imazere.slimefun.api.catalog.gameplay.MultiToolBindings;
import io.github.imazere.slimefun.api.catalog.gameplay.RuneItemBindings;
import io.github.imazere.slimefun.api.catalog.gameplay.RuneItemEffects;
import io.github.imazere.slimefun.api.catalog.gameplay.SpecialtyToolBindings;
import io.github.imazere.slimefun.api.catalog.gameplay.WearableGameplayBindings;
import io.github.imazere.slimefun.api.event.ItemUseContext;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.world.StaticWorldEnvironmentView;

/**
 * Confirms logical gameplay bindings for categories the frozen fourth confirm still demotes —
 * without expanding effect-proof registries.
 */
class RejectedCategoryGameplaySourceTest {
  @Test
  void backpacksRunesWearablesMultiToolsBarterDispatchWithWorldEffects() {
    SlimefunApi api = SlimefunApi.createDefault();
    io.github.imazere.slimefun.api.catalog.gameplay.ToolWorldBindings.register(api);
    WearableGameplayBindings.register(api);
    RuneItemBindings.register(api);

    java.util.UUID player = java.util.UUID.randomUUID();
    StaticWorldEnvironmentView world = new StaticWorldEnvironmentView("minecraft:overworld");
    world.setBlockId(4, 64, 4, "minecraft:stone");
    world.setBlockId(16, 64, 16, "minecraft:piglin_head");
    SpecialtyToolBindings.playerWorlds().put(player, world);

    SlimefunItemId backpack = SlimefunItemId.parse("slimefun:small_backpack");
    assertTrue(api.listeners().dispatchItemUse(ItemUseContext.inAir(backpack, player, "t", false)));

    SlimefunItemId rune = SlimefunItemId.parse("slimefun:ancient_rune_water");
    assertFalse(
        api.listeners()
            .dispatchItemUse(
                new ItemUseContext(
                    rune, player, "t", true, 4, 64, 4, "minecraft:wheat@age=2")));
    assertFalse(RuneItemEffects.runeTouchedBlock(player));

    SlimefunItemId jetpack = SlimefunItemId.parse("slimefun:steel_jetpack");
    io.github.imazere.slimefun.api.catalog.gameplay.PlayerWearableState.seedCharge(
        player, jetpack, 100f);
    WearableGameplayBindings.playerWorlds().put(player, world);
    assertTrue(api.listeners().dispatchItemUse(ItemUseContext.inAir(jetpack, player, "t", false)));

    SlimefunItemId multi = SlimefunItemId.parse("slimefun:steel_multi_tool");
    assertTrue(
        api.listeners()
            .dispatchItemUse(
                new ItemUseContext(
                    multi, player, "t", true, 4, 64, 4, "minecraft:stone")));
    assertTrue(world.blockIdAt(4, 64, 4).orElse("").equals("minecraft:air"));

    SlimefunItemId gold = SlimefunItemId.parse("slimefun:gold_4k");
    assertTrue(
        api.listeners()
            .dispatchItemUse(
                new ItemUseContext(
                    gold, player, "t", true, 16, 64, 16, "minecraft:piglin_head")));
    assertTrue(BarterDropBindings.barterGranted(api, player));

    assertTrue(BackpackSpec.isBackpack(backpack));
  }
}