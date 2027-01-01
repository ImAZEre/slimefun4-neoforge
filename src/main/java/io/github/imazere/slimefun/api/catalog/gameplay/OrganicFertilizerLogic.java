package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/** Crop-age acceleration for organic fertilizers (shared with NeoForge bridge). */
public final class OrganicFertilizerLogic {
    public static final Set<String> ORGANIC_FOOD_PATHS = Set.of(
            "organic_food",
            "organic_food_wheat",
            "organic_food_carrot",
            "organic_food_potato",
            "organic_food_seeds",
            "organic_food_beetroot",
            "organic_food_melon",
            "organic_food_apple",
            "organic_food_sweet_berries",
            "organic_food_kelp",
            "organic_food_cocoa",
            "organic_food_seagrass");

    public static final Set<String> FERTILIZER_PATHS = Set.of(
            "fertilizer",
            "fertilizer_wheat",
            "fertilizer_carrot",
            "fertilizer_potato",
            "fertilizer_seeds",
            "fertilizer_beetroot",
            "fertilizer_melon",
            "fertilizer_apple",
            "fertilizer_sweet_berries",
            "fertilizer_kelp",
            "fertilizer_cocoa",
            "fertilizer_seagrass");

    private static final int MAX_CROP_AGE = 7;

    private OrganicFertilizerLogic() {}

    /**
     * API / offline view: block ids use {@code minecraft:wheat@age=3} (max age {@value MAX_CROP_AGE}).
     */
    public static Optional<String> ageCropBlockId(String blockId) {
        if (blockId == null || blockId.isBlank()) {
            return Optional.empty();
        }
        String base = blockId;
        int age = -1;
        int at = blockId.indexOf("@age=");
        if (at >= 0) {
            base = blockId.substring(0, at);
            try {
                age = Integer.parseInt(blockId.substring(at + 5));
            } catch (NumberFormatException ex) {
                return Optional.empty();
            }
        }
        if (!isGrowableCrop(base)) {
            return Optional.empty();
        }
        if (age < 0) {
            age = 0;
        }
        if (age >= MAX_CROP_AGE) {
            return Optional.empty();
        }
        return Optional.of(base.toLowerCase(Locale.ROOT) + "@age=" + (age + 1));
    }

    private static boolean isGrowableCrop(String blockId) {
        String id = blockId.toLowerCase(Locale.ROOT);
        return id.endsWith("wheat")
                || id.endsWith("carrots")
                || id.endsWith("potatoes")
                || id.endsWith("beetroots")
                || id.endsWith("nether_wart")
                || id.contains("sweet_berry");
    }
}