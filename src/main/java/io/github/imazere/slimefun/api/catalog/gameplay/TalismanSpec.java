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
 * Combat-facing talisman definitions from upstream {@code SlimefunItemSetup} ctor args.
 *
 * <p>Non-combat talismans (miner/farmer/magician/…) remain registered for inventory presence but
 * do not participate in {@link TalismanCombat} damage procs.
 */
public final class TalismanSpec {
    public enum Trigger {
        INCOMING_DAMAGE,
        PROJECTILE_INCOMING,
        FIRE_INCOMING,
        FALL_INCOMING,
        OUTGOING_MELEE
    }

    private static final Map<SlimefunItemId, TalismanSpec> BY_ID = new LinkedHashMap<>();

    static {
        // chance default 100 when omitted in 3-arg-effect ctors
        register("angel_talisman", false, true, 75, Trigger.FALL_INCOMING);
        register("fire_talisman", true, true, 100, Trigger.FIRE_INCOMING);
        register("lava_talisman", true, true, 100, Trigger.FIRE_INCOMING);
        register("warrior_talisman", true, true, 100, Trigger.INCOMING_DAMAGE);
        register("knight_talisman", true, true, 30, Trigger.INCOMING_DAMAGE);
        register("whirlwind_talisman", false, true, 60, Trigger.PROJECTILE_INCOMING);
        register("water_talisman", true, true, 100, Trigger.INCOMING_DAMAGE);
    }

    private final SlimefunItemId id;
    private final boolean consumable;
    private final boolean cancelEvent;
    private final int chance;
    private final Set<Trigger> triggers;

    public TalismanSpec(
            SlimefunItemId id,
            boolean consumable,
            boolean cancelEvent,
            int chance,
            Set<Trigger> triggers) {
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

    public boolean matches(DamageType type, boolean targetIsPlayer, boolean attackerIsPlayer) {
        for (Trigger trigger : triggers) {
            switch (trigger) {
                case FALL_INCOMING -> {
                    if (targetIsPlayer && type == DamageType.OTHER) {
                        return true;
                    }
                }
                case FIRE_INCOMING -> {
                    if (targetIsPlayer && type == DamageType.FIRE) {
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

    public static Map<SlimefunItemId, TalismanSpec> combatAll() {
        return Collections.unmodifiableMap(BY_ID);
    }

    private static void register(
            String path, boolean consumable, boolean cancel, int chance, Trigger... triggers) {
        SlimefunItemId id = new SlimefunItemId("slimefun", path);
        BY_ID.put(
                id,
                new TalismanSpec(
                        id, consumable, cancel, chance, EnumSet.copyOf(List.of(triggers))));
    }
}
