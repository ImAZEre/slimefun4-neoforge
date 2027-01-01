package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import io.github.imazere.slimefun.api.combat.DamageType;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Talisman definitions from upstream {@code SlimefunItemSetup} ctor args (combat + non-combat).
 */
public final class TalismanSpec {
    public enum Trigger {
        INCOMING_DAMAGE,
        ENTITY_ATTACK_INCOMING,
        PROJECTILE_INCOMING,
        FIRE_INCOMING,
        LAVA_INCOMING,
        DROWNING_INCOMING,
        FALL_INCOMING,
        OUTGOING_MELEE,
        BLOCK_BREAK,
        CROP_HARVEST,
        ENTITY_KILL,
        ENCHANT,
        SPRINT,
        EXP_GAIN,
        ITEM_BREAK
    }

    private static final Map<SlimefunItemId, TalismanSpec> BY_ID = new LinkedHashMap<>();

    static {
        // Combat / potion-bearing
        register(
                "angel_talisman",
                false,
                true,
                75,
                List.of(),
                Trigger.FALL_INCOMING);
        register(
                "fire_talisman",
                true,
                true,
                100,
                List.of(effect("minecraft:fire_resistance", 3600, 4)),
                Trigger.FIRE_INCOMING);
        register(
                "lava_talisman",
                true,
                true,
                100,
                List.of(effect("minecraft:fire_resistance", 3600, 4)),
                Trigger.LAVA_INCOMING);
        register(
                "warrior_talisman",
                true,
                true,
                100,
                List.of(effect("minecraft:strength", 3600, 2)),
                Trigger.ENTITY_ATTACK_INCOMING);
        register(
                "knight_talisman",
                true,
                true,
                30,
                List.of(effect("minecraft:regeneration", 100, 3)),
                Trigger.ENTITY_ATTACK_INCOMING);
        register(
                "whirlwind_talisman",
                false,
                true,
                60,
                List.of(),
                Trigger.PROJECTILE_INCOMING);
        register(
                "water_talisman",
                true,
                true,
                100,
                List.of(effect("minecraft:water_breathing", 3600, 4)),
                Trigger.DROWNING_INCOMING);
        register(
                "traveller_talisman",
                false,
                false,
                60,
                List.of(effect("minecraft:speed", 3600, 2)),
                Trigger.SPRINT);
        register(
                "caveman_talisman",
                false,
                false,
                50,
                List.of(effect("minecraft:haste", 800, 2)),
                Trigger.BLOCK_BREAK);

        // Non-combat procs (no potion unless noted)
        register("anvil_talisman", true, false, 100, List.of(), Trigger.ITEM_BREAK);
        register("miner_talisman", false, false, 20, List.of(), Trigger.BLOCK_BREAK);
        register("farmer_talisman", false, false, 20, List.of(), Trigger.CROP_HARVEST);
        register("hunter_talisman", false, false, 20, List.of(), Trigger.ENTITY_KILL);
        register("magician_talisman", false, false, 80, List.of(), Trigger.ENCHANT);
        register("wizard_talisman", false, false, 60, List.of(), Trigger.ENCHANT);
        register("wise_talisman", false, false, 20, List.of(), Trigger.EXP_GAIN);
    }

    private final SlimefunItemId id;
    private final boolean consumable;
    private final boolean cancelEvent;
    private final int chance;
    private final Set<Trigger> triggers;
    private final List<TalismanEffect> effects;

    public TalismanSpec(
            SlimefunItemId id,
            boolean consumable,
            boolean cancelEvent,
            int chance,
            Set<Trigger> triggers,
            List<TalismanEffect> effects) {
        this.id = Objects.requireNonNull(id, "id");
        this.consumable = consumable;
        this.cancelEvent = cancelEvent;
        if (chance < 1 || chance > 100) {
            throw new IllegalArgumentException("chance must be 1..100");
        }
        this.chance = chance;
        this.triggers = Set.copyOf(Objects.requireNonNull(triggers, "triggers"));
        if (this.triggers.isEmpty()) {
            throw new IllegalArgumentException("triggers must not be empty");
        }
        this.effects = List.copyOf(Objects.requireNonNull(effects, "effects"));
    }

    public SlimefunItemId id() {
        return id;
    }

    public boolean consumable() {
        return consumable;
    }

    public boolean cancelEvent() {
        return cancelEvent;
    }

    public int chance() {
        return chance;
    }

    public Set<Trigger> triggers() {
        return triggers;
    }

    public List<TalismanEffect> effects() {
        return effects;
    }

    public boolean hasTrigger(Trigger trigger) {
        return triggers.contains(Objects.requireNonNull(trigger, "trigger"));
    }

    public boolean matches(DamageType type, boolean targetIsPlayer, boolean attackerIsPlayer) {
        for (Trigger trigger : triggers) {
            switch (trigger) {
                case FALL_INCOMING -> {
                    if (targetIsPlayer && type == DamageType.FALL) {
                        return true;
                    }
                }
                case ENTITY_ATTACK_INCOMING -> {
                    if (targetIsPlayer && type == DamageType.ENTITY_ATTACK) {
                        return true;
                    }
                }
                case FIRE_INCOMING -> {
                    if (targetIsPlayer && type == DamageType.FIRE) {
                        return true;
                    }
                }
                case LAVA_INCOMING -> {
                    if (targetIsPlayer && type == DamageType.LAVA) {
                        return true;
                    }
                }
                case DROWNING_INCOMING -> {
                    if (targetIsPlayer && type == DamageType.DROWNING) {
                        return true;
                    }
                }
                case PROJECTILE_INCOMING -> {
                    if (targetIsPlayer && type == DamageType.PROJECTILE) {
                        return true;
                    }
                }
                case INCOMING_DAMAGE -> {
                    if (targetIsPlayer) {
                        return true;
                    }
                }
                case OUTGOING_MELEE -> {
                    if (attackerIsPlayer && type == DamageType.MELEE) {
                        return true;
                    }
                }
                default -> {}
            }
        }
        return false;
    }

    public static Optional<TalismanSpec> get(SlimefunItemId id) {
        return Optional.ofNullable(BY_ID.get(Objects.requireNonNull(id, "id")));
    }

    public static Map<SlimefunItemId, TalismanSpec> all() {
        return Collections.unmodifiableMap(BY_ID);
    }

    /** Combat-facing subset (damage-related triggers). */
    public static java.util.Set<SlimefunItemId> allIds() {
        return java.util.Collections.unmodifiableSet(BY_ID.keySet());
    }

    public static Map<SlimefunItemId, TalismanSpec> combatAll() {
        Map<SlimefunItemId, TalismanSpec> out = new LinkedHashMap<>();
        for (Map.Entry<SlimefunItemId, TalismanSpec> entry : BY_ID.entrySet()) {
            TalismanSpec spec = entry.getValue();
            if (spec.hasTrigger(Trigger.INCOMING_DAMAGE)
                    || spec.hasTrigger(Trigger.PROJECTILE_INCOMING)
                    || spec.hasTrigger(Trigger.FIRE_INCOMING)
                    || spec.hasTrigger(Trigger.LAVA_INCOMING)
                    || spec.hasTrigger(Trigger.DROWNING_INCOMING)
                    || spec.hasTrigger(Trigger.FALL_INCOMING)
                    || spec.hasTrigger(Trigger.ENTITY_ATTACK_INCOMING)
                    || spec.hasTrigger(Trigger.OUTGOING_MELEE)) {
                out.put(entry.getKey(), spec);
            }
        }
        return Collections.unmodifiableMap(out);
    }

    private static TalismanEffect effect(String id, int duration, int amplifier) {
        return new TalismanEffect(id, duration, amplifier);
    }

    private static void register(
            String path,
            boolean consumable,
            boolean cancel,
            int chance,
            List<TalismanEffect> effects,
            Trigger... triggers) {
        SlimefunItemId id = new SlimefunItemId("slimefun", path);
        BY_ID.put(
                id,
                new TalismanSpec(
                        id,
                        consumable,
                        cancel,
                        chance,
                        EnumSet.copyOf(List.of(triggers)),
                        effects));
    }
}
