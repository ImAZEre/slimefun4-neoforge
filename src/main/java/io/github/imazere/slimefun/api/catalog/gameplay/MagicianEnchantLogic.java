package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Predicate;

/**
 * Magician / Wizard talisman enchant mutations (upstream {@code MagicianTalisman} / wizard path).
 *
 * <p>Platform-agnostic: callers supply candidate enchant ids that can apply to the item.
 */
public final class MagicianEnchantLogic {
    public record EnchantPick(String enchantId, int level) {}

    private MagicianEnchantLogic() {}

    /**
     * Picks a random extra enchantment not conflicting with {@code existing}, preferring candidates
     * that pass {@code applicable}.
     */
    public static Optional<EnchantPick> pickExtra(
            Set<String> existingEnchantIds,
            List<EnchantPick> candidates,
            Predicate<EnchantPick> applicable) {
        Objects.requireNonNull(existingEnchantIds, "existingEnchantIds");
        Objects.requireNonNull(candidates, "candidates");
        Objects.requireNonNull(applicable, "applicable");
        List<EnchantPick> enabled = new ArrayList<>();
        for (EnchantPick candidate : candidates) {
            if (existingEnchantIds.contains(candidate.enchantId())) {
                continue;
            }
            if (!applicable.test(candidate)) {
                continue;
            }
            enabled.add(candidate);
        }
        if (enabled.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(enabled.get(ThreadLocalRandom.current().nextInt(enabled.size())));
    }

    /**
     * Wizard: with 40% chance lower each enchant level &gt; 1, then force fortune 3–5 when fortune is
     * allowed.
     *
     * @return mutated map of enchantId → level (caller applies)
     */
    public static java.util.Map<String, Integer> applyWizardBoost(
            java.util.Map<String, Integer> enchantments, boolean allowFortune) {
        Objects.requireNonNull(enchantments, "enchantments");
        java.util.Map<String, Integer> result = new java.util.LinkedHashMap<>(enchantments);
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (var entry : List.copyOf(result.entrySet())) {
            if (entry.getValue() > 1 && random.nextInt(100) < 40) {
                result.put(entry.getKey(), entry.getValue() - 1);
            }
        }
        if (allowFortune && !result.containsKey("minecraft:silk_touch")) {
            result.put("minecraft:fortune", random.nextInt(3) + 3);
        }
        return result;
    }
}
