package io.github.imazere.slimefun.bridge.gadget;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;

import io.github.imazere.slimefun.api.catalog.gameplay.MagicianEnchantLogic;
import io.github.imazere.slimefun.api.catalog.gameplay.TalismanProc;
import io.github.imazere.slimefun.api.catalog.gameplay.TalismanSpec;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.bridge.combat.CombatGameEvents;

/**
 * Mutates pending enchant-table enchantments before {@code Item.applyEnchantments}, matching upstream
 * {@code EnchantItemEvent} timing.
 */
public final class TalismanEnchantmentHooks {
    private TalismanEnchantmentHooks() {}

    public static void mutateBeforeApply(Player player, ItemStack toEnchant, List<EnchantmentInstance> pending) {
        if (player.level().isClientSide() || pending.isEmpty()) {
            return;
        }
        List<SlimefunItemId> carried = CombatGameEvents.collectTalismanIds(player);

        Optional<TalismanProc.Activation> magician =
                TalismanProc.tryActivate(TalismanSpec.Trigger.ENCHANT, carried);
        if (magician.isPresent()
                && "magician_talisman".equals(magician.get().talismanId().path())) {
            applyMagicianExtra(player, toEnchant, pending);
        }

        if (!wizardPathAllowed(player, toEnchant, pending)) {
            return;
        }
        Optional<TalismanProc.Activation> wizard = TalismanProc.tryActivate(
                TalismanSpec.Trigger.ENCHANT,
                carried.stream().filter(id -> "wizard_talisman".equals(id.path())).toList());
        if (wizard.isPresent()) {
            applyWizardBoost(player, pending);
        }
    }

    private static boolean wizardPathAllowed(
            Player player, ItemStack toEnchant, List<EnchantmentInstance> pending) {
        for (EnchantmentInstance instance : pending) {
            if (instance.enchantment().is(Enchantments.SILK_TOUCH)) {
                return false;
            }
        }
        var lookup = player.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        return lookup.get(Enchantments.FORTUNE)
                .map(h -> h.value().canEnchant(toEnchant))
                .orElse(false);
    }

    private static void applyMagicianExtra(
            Player player, ItemStack toEnchant, List<EnchantmentInstance> pending) {
        Set<String> existing = new HashSet<>();
        List<Holder<Enchantment>> existingHolders = new ArrayList<>();
        for (EnchantmentInstance instance : pending) {
            Holder<Enchantment> holder = instance.enchantment();
            existingHolders.add(holder);
            holder.unwrapKey()
                    .map(ResourceKey::identifier)
                    .map(Object::toString)
                    .ifPresent(existing::add);
        }
        var lookup = player.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        List<MagicianEnchantLogic.EnchantPick> candidates = new ArrayList<>();
        lookup.listElements().forEach(ref -> {
            String id = ref.key().identifier().toString();
            int max = Math.max(1, ref.value().getMaxLevel());
            for (int level = 1; level <= max; level++) {
                candidates.add(new MagicianEnchantLogic.EnchantPick(id, level));
            }
        });
        Optional<MagicianEnchantLogic.EnchantPick> pick = MagicianEnchantLogic.pickExtra(
                existing,
                candidates,
                candidate -> {
                    Optional<Holder.Reference<Enchantment>> holder = lookup.get(
                            ResourceKey.create(
                                    Registries.ENCHANTMENT, Identifier.parse(candidate.enchantId())));
                    if (holder.isEmpty()) {
                        return false;
                    }
                    for (Holder<Enchantment> existingHolder : existingHolders) {
                        if (!Enchantment.areCompatible(existingHolder, holder.get())) {
                            return false;
                        }
                    }
                    if (toEnchant.is(Items.BOOK)) {
                        return false;
                    }
                    return holder.get().value().canEnchant(toEnchant);
                });
        pick.ifPresent(extra -> lookup.get(
                        ResourceKey.create(Registries.ENCHANTMENT, Identifier.parse(extra.enchantId())))
                .ifPresent(h -> pending.add(new EnchantmentInstance(h, extra.level()))));
    }

    private static void applyWizardBoost(Player player, List<EnchantmentInstance> pending) {
        Map<String, Integer> map = new LinkedHashMap<>();
        for (EnchantmentInstance instance : pending) {
            String id = instance.enchantment()
                    .unwrapKey()
                    .map(ResourceKey::identifier)
                    .map(Object::toString)
                    .orElse("");
            if (!id.isEmpty()) {
                map.merge(id, instance.level(), Math::max);
            }
        }
        Map<String, Integer> boosted = MagicianEnchantLogic.applyWizardBoost(map, true);
        var lookup = player.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        pending.clear();
        for (var entry : boosted.entrySet()) {
            lookup.get(ResourceKey.create(Registries.ENCHANTMENT, Identifier.parse(entry.getKey())))
                    .ifPresent(h -> pending.add(new EnchantmentInstance(h, entry.getValue())));
        }
    }
}