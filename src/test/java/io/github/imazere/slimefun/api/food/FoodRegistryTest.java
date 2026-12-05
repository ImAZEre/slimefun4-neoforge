package io.github.imazere.slimefun.api.food;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.item.SlimefunItemId;

class FoodRegistryTest {
    @Test
    void registersFoodWithEffect() {
        FoodRegistry foods = new FoodRegistry();
        SlimefunItemId apple = SlimefunItemId.parse("exoticgarden:apple_pie");
        foods.register(FoodComponent.builder(apple)
                .nutrition(6)
                .saturation(1.2f)
                .effect(FoodEffect.of("minecraft:regeneration", 100, 0))
                .build());
        assertEquals(1, foods.size());
        assertTrue(foods.get(apple).isPresent());
        assertEquals(6, foods.get(apple).orElseThrow().nutrition());
        assertEquals(1, foods.get(apple).orElseThrow().effects().size());
    }
}
