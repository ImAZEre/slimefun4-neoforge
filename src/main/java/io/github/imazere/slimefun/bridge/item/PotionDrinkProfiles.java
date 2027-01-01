package io.github.imazere.slimefun.bridge.item;

import java.util.Optional;

/** Upstream juice / medicine potion colors (Bukkit {@code Color} RGB), not water potions. */
public final class PotionDrinkProfiles {
    private PotionDrinkProfiles() {}

    public record Profile(int customColorArgb) {}

    public static Optional<Profile> forPath(String path) {
        return Optional.ofNullable(PROFILES.get(path));
    }

    private static Profile p(int r, int g, int b) {
        return new Profile(0xFF000000 | (r << 16) | (g << 8) | b);
    }

    private static final java.util.Map<String, Profile> PROFILES =
            java.util.Map.ofEntries(
                    java.util.Map.entry("apple_juice", p(255, 85, 85)),
                    java.util.Map.entry("melon_juice", p(255, 85, 85)),
                    java.util.Map.entry("carrot_juice", p(255, 170, 0)),
                    java.util.Map.entry("pumpkin_juice", p(255, 170, 0)),
                    java.util.Map.entry("sweet_berry_juice", p(255, 85, 85)),
                    java.util.Map.entry("glow_berry_juice", p(255, 170, 0)),
                    java.util.Map.entry("golden_apple_juice", p(255, 255, 85)),
                    java.util.Map.entry("christmas_milk", p(255, 255, 255)),
                    java.util.Map.entry("christmas_chocolate_milk", p(128, 0, 0)),
                    java.util.Map.entry("christmas_egg_nog", p(170, 170, 170)),
                    java.util.Map.entry("christmas_apple_cider", p(255, 85, 85)),
                    java.util.Map.entry("christmas_hot_chocolate", p(128, 0, 0)),
                    java.util.Map.entry("medicine", p(255, 85, 85)));
}