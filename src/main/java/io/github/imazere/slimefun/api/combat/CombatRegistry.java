package io.github.imazere.slimefun.api.combat;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Registers projectiles, damage listeners, and per-tool damage modifiers for Warfare / gear.
 */
public final class CombatRegistry {
    private final Map<SlimefunItemId, ProjectileDefinition> projectiles = new LinkedHashMap<>();
    private final Map<SlimefunItemId, List<DamageListener>> weaponListeners =
            new ConcurrentHashMap<>();
    private final Map<SlimefunItemId, List<DamageListener>> projectileListeners =
            new ConcurrentHashMap<>();
    private final List<DamageListener> globalListeners = new ArrayList<>();
    private final Map<SlimefunItemId, List<ToolDamageModifier>> toolModifiers =
            new ConcurrentHashMap<>();

    public synchronized ProjectileDefinition registerProjectile(ProjectileDefinition definition) {
        Objects.requireNonNull(definition, "definition");
        if (projectiles.containsKey(definition.id())) {
            throw new IllegalStateException("Projectile already registered: " + definition.id());
        }
        projectiles.put(definition.id(), definition);
        return definition;
    }

    public synchronized Optional<ProjectileDefinition> getProjectile(SlimefunItemId id) {
        return Optional.ofNullable(projectiles.get(Objects.requireNonNull(id, "id")));
    }

    public synchronized Collection<ProjectileDefinition> projectiles() {
        return Collections.unmodifiableCollection(projectiles.values());
    }

    public void onWeaponDamage(SlimefunItemId weaponId, DamageListener listener) {
        weaponListeners
                .computeIfAbsent(Objects.requireNonNull(weaponId, "weaponId"), k -> new ArrayList<>())
                .add(Objects.requireNonNull(listener, "listener"));
    }

    public void onProjectileDamage(SlimefunItemId projectileId, DamageListener listener) {
        projectileListeners
                .computeIfAbsent(
                        Objects.requireNonNull(projectileId, "projectileId"), k -> new ArrayList<>())
                .add(Objects.requireNonNull(listener, "listener"));
    }

    public synchronized void onAnyDamage(DamageListener listener) {
        globalListeners.add(Objects.requireNonNull(listener, "listener"));
    }

    public void onToolDamage(SlimefunItemId toolId, ToolDamageModifier modifier) {
        toolModifiers
                .computeIfAbsent(Objects.requireNonNull(toolId, "toolId"), k -> new ArrayList<>())
                .add(Objects.requireNonNull(modifier, "modifier"));
    }

    /**
     * Applies tool modifiers then dispatches listeners. Returns {@code false} if canceled.
     */
    public boolean dispatchDamage(DamageContext context) {
        Objects.requireNonNull(context, "context");
        float amount = context.amount();
        if (context.weaponId().isPresent()) {
            List<ToolDamageModifier> mods = toolModifiers.get(context.weaponId().get());
            if (mods != null) {
                for (ToolDamageModifier mod : List.copyOf(mods)) {
                    amount = mod.modify(context, amount);
                    if (amount < 0) {
                        throw new IllegalStateException("modifier returned negative damage");
                    }
                }
            }
        }
        context.setAmount(amount);

        if (context.weaponId().isPresent()
                && dispatch(
                        weaponListeners.get(context.weaponId().get()),
                        listener -> listener.onDamage(context))) {
            return !context.isCanceled();
        }
        if (context.projectileId().isPresent()
                && dispatch(
                        projectileListeners.get(context.projectileId().get()),
                        listener -> listener.onDamage(context))) {
            return !context.isCanceled();
        }
        dispatch(globalListeners, listener -> listener.onDamage(context));
        return !context.isCanceled();
    }

    public synchronized int projectileCount() {
        return projectiles.size();
    }

    public int listenerCount() {
        return globalListeners.size()
                + weaponListeners.values().stream().mapToInt(List::size).sum()
                + projectileListeners.values().stream().mapToInt(List::size).sum();
    }

    private static boolean dispatch(List<DamageListener> listeners, Function<DamageListener, Boolean> call) {
        if (listeners == null || listeners.isEmpty()) {
            return false;
        }
        for (DamageListener listener : List.copyOf(listeners)) {
            if (Boolean.TRUE.equals(call.apply(listener))) {
                return true;
            }
        }
        return false;
    }
}
