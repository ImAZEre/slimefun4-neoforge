package io.github.imazere.slimefun.api.guide;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

/**
 * Per-world guide enable/disable (upstream world settings service analogue).
 */
public final class GuideWorldSettings {
    private final Set<String> disabledWorlds = new LinkedHashSet<>();
    private boolean enabledByDefault = true;

    public synchronized void setEnabledByDefault(boolean enabledByDefault) {
        this.enabledByDefault = enabledByDefault;
    }

    public synchronized boolean enabledByDefault() {
        return enabledByDefault;
    }

    public synchronized void disableWorld(String worldName) {
        disabledWorlds.add(Objects.requireNonNull(worldName, "worldName"));
    }

    public synchronized void enableWorld(String worldName) {
        disabledWorlds.remove(Objects.requireNonNull(worldName, "worldName"));
    }

    public synchronized boolean isWorldEnabled(String worldName) {
        Objects.requireNonNull(worldName, "worldName");
        if (disabledWorlds.contains(worldName)) {
            return false;
        }
        return enabledByDefault;
    }

    public synchronized Set<String> disabledWorlds() {
        return Collections.unmodifiableSet(new LinkedHashSet<>(disabledWorlds));
    }
}
