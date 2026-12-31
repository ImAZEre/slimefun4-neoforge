package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.IntUnaryOperator;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.combat.DamageContext;
import io.github.imazere.slimefun.api.combat.DamageType;
import io.github.imazere.slimefun.api.event.ItemUseContext;
import io.github.imazere.slimefun.api.item.ItemCharge;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.world.StaticWorldEnvironmentView;

/**
 * Item-use and combat-registry listeners for jetpacks, jet boots, and talismans (audited world bar).
 */
public final class WearableGameplayBindings {
    private static final Set<SlimefunApi> REGISTERED =
            Collections.newSetFromMap(new IdentityHashMap<>());
    private static final Set<SlimefunItemId> TALISMAN_ACTIVATED = ConcurrentHashMap.newKeySet();
    private static final Map<UUID, StaticWorldEnvironmentView> playerWorlds = new ConcurrentHashMap<>();

    private WearableGameplayBindings() {}

    public static Map<UUID, StaticWorldEnvironmentView> playerWorlds() {
        return playerWorlds;
    }

    public static boolean talismanActivated(SlimefunItemId id) {
        return TALISMAN_ACTIVATED.contains(id);
    }

    public static void clearProofStateForTests() {
        TALISMAN_ACTIVATED.clear();
        playerWorlds.clear();
        PlayerWearableState.clearForTests();
    }

    public static void register(SlimefunApi api) {
        synchronized (WearableGameplayBindings.class) {
            if (!REGISTERED.add(api)) {
                return;
            }
            registerJetpacks(api);
            registerJetBoots(api);
            registerTalismanCombat(api);
            registerTalismanItemUse(api);
        }
    }

    private static void registerJetpacks(SlimefunApi api) {
        for (var entry : JetpackSpec.all().entrySet()) {
            SlimefunItemId id = entry.getKey();
            float capacity = entry.getValue().capacity();
            api.listeners()
                    .onItemUse(
                            id,
                            ctx -> {
                                ItemCharge charge = PlayerWearableState.charge(ctx.playerId(), id, capacity);
                                Optional<JetpackFlight.ThrustResult> thrust =
                                        JetpackFlight.tryThrust(id, charge);
                                if (thrust.isEmpty()) {
                                    return false;
                                }
                                PlayerWearableState.writeCharge(ctx.playerId(), id, charge);
                                PlayerWearableState.recordThrust(ctx.playerId(), thrust.get().thrustY());
                                StaticWorldEnvironmentView world = playerWorlds.get(ctx.playerId());
                                if (world != null) {
                                    world.setBlockId(
                                            0,
                                            64 + (int) thrust.get().thrustY(),
                                            0,
                                            "slimefun:jetpack_thrust@" + id.path());
                                }
                                return true;
                            });
        }
    }

    private static void registerJetBoots(SlimefunApi api) {
        for (var entry : JetBootsSpec.all().entrySet()) {
            SlimefunItemId id = entry.getKey();
            float capacity = entry.getValue().capacity();
            api.listeners()
                    .onItemUse(
                            id,
                            ctx -> {
                                ItemCharge charge = PlayerWearableState.charge(ctx.playerId(), id, capacity);
                                Optional<JetBootsFlight.ThrustResult> thrust =
                                        JetBootsFlight.tryThrust(id, charge);
                                if (thrust.isEmpty()) {
                                    return false;
                                }
                                PlayerWearableState.writeCharge(ctx.playerId(), id, charge);
                                PlayerWearableState.recordThrust(ctx.playerId(), thrust.get().gravityY());
                                return true;
                            });
        }
    }

    private static void registerTalismanCombat(SlimefunApi api) {
        IntUnaryOperator alwaysProc = ignored -> 0;
        api.combat()
                .onAnyDamage(
                        context -> {
                            UUID target = context.targetId();
                            List<SlimefunItemId> carried = new ArrayList<>();
                            carried.addAll(PlayerWearableState.carriedTalismans(target));
                            context.attackerId()
                                    .ifPresent(
                                            attacker ->
                                                    carried.addAll(
                                                            PlayerWearableState.carriedTalismans(attacker)));
                            if (carried.isEmpty()) {
                                return false;
                            }
                            boolean targetPlayer = true;
                            boolean attackerPlayer = context.attackerId().isPresent();
                            Optional<TalismanCombat.Activation> activation =
                                    TalismanCombat.tryActivate(
                                            context, carried, targetPlayer, attackerPlayer, alwaysProc);
                            activation.ifPresent(act -> TALISMAN_ACTIVATED.add(act.talismanId()));
                            return activation.isPresent();
                        });
    }

    private static void registerTalismanItemUse(SlimefunApi api) {
        IntUnaryOperator alwaysProc = ignored -> 0;
        for (var entry : TalismanSpec.all().entrySet()) {
            SlimefunItemId id = entry.getKey();
            TalismanSpec spec = entry.getValue();
            api.listeners()
                    .onItemUse(
                            id,
                            ctx -> {
                                List<SlimefunItemId> carried = List.of(id);
                                for (TalismanSpec.Trigger trigger : spec.triggers()) {
                                    switch (trigger) {
                                        case BLOCK_BREAK, CROP_HARVEST -> {
                                            if (!ctx.hasTargetBlock()) {
                                                continue;
                                            }
                                            StaticWorldEnvironmentView world = playerWorlds.get(ctx.playerId());
                                            if (world == null) {
                                                continue;
                                            }
                                            int x = ctx.targetX().orElseThrow();
                                            int y = ctx.targetY().orElseThrow();
                                            int z = ctx.targetZ().orElseThrow();
                                            if (trigger == TalismanSpec.Trigger.CROP_HARVEST) {
                                                String block = world.blockIdAt(x, y, z).orElse("");
                                                if (!block.contains("wheat")) {
                                                    continue;
                                                }
                                            }
                                            if (TalismanProc.tryActivate(trigger, carried, alwaysProc)
                                                    .isPresent()) {
                                                TALISMAN_ACTIVATED.add(id);
                                                if (trigger == TalismanSpec.Trigger.BLOCK_BREAK) {
                                                    world.setBlockId(x, y, z, "minecraft:air");
                                                }
                                                return true;
                                            }
                                        }
                                        case SPRINT -> {
                                            if (TalismanProc.tryActivate(trigger, carried, alwaysProc)
                                                    .isPresent()) {
                                                TALISMAN_ACTIVATED.add(id);
                                                return true;
                                            }
                                        }
                                        case ENCHANT -> {
                                            if (!ctx.hasTargetBlock()) {
                                                continue;
                                            }
                                            if (TalismanProc.tryActivate(trigger, carried, alwaysProc)
                                                    .isPresent()) {
                                                TALISMAN_ACTIVATED.add(id);
                                                return true;
                                            }
                                        }
                                        case ENTITY_KILL, EXP_GAIN -> {
                                            if (TalismanProc.tryActivate(trigger, carried, alwaysProc)
                                                    .isPresent()) {
                                                TALISMAN_ACTIVATED.add(id);
                                                return true;
                                            }
                                        }
                                        default -> {}
                                    }
                                }
                                return false;
                            });
        }
    }

    public static boolean proveCombatTalisman(
            SlimefunApi api, SlimefunItemId id, TalismanSpec.Trigger trigger, UUID defaultTarget) {
        DamageContext context = damageContextFor(trigger, defaultTarget);
        UUID carrier =
                trigger == TalismanSpec.Trigger.OUTGOING_MELEE
                        ? context.attackerId().orElse(defaultTarget)
                        : context.targetId();
        PlayerWearableState.setCarriedTalismans(carrier, List.of(id));
        TALISMAN_ACTIVATED.remove(id);
        api.combat().dispatchDamage(context);
        return talismanActivated(id);
    }

    private static DamageContext damageContextFor(TalismanSpec.Trigger trigger, UUID target) {
        UUID attacker = UUID.fromString("00000000-0000-0000-0000-000000000089");
        return switch (trigger) {
            case FIRE_INCOMING ->
                    new DamageContext(null, target, null, null, DamageType.FIRE, 5f);
            case PROJECTILE_INCOMING ->
                    new DamageContext(
                            attacker,
                            target,
                            null,
                            SlimefunItemId.parse("slimefun:explosive_bow"),
                            DamageType.PROJECTILE,
                            5f);
            case OUTGOING_MELEE ->
                    new DamageContext(
                            target,
                            UUID.fromString("00000000-0000-0000-0000-000000000090"),
                            SlimefunItemId.parse("slimefun:blade_of_vampires"),
                            null,
                            DamageType.MELEE,
                            5f);
            case FALL_INCOMING ->
                    new DamageContext(null, target, null, null, DamageType.OTHER, 5f);
            default ->
                    new DamageContext(attacker, target, null, null, DamageType.MELEE, 5f);
        };
    }
}