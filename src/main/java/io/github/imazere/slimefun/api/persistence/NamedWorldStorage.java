package io.github.imazere.slimefun.api.persistence;

import java.util.Objects;
import java.util.Optional;

/**
 * Convenience keys for barrel / warp-style persistence on top of {@link WorldPersistenceHooks}.
 */
public final class NamedWorldStorage {
    public static final String BARREL_PREFIX = "barrel:";
    public static final String WARP_PREFIX = "warp:";
    public static final String BACKPACK_PREFIX = "backpack:";
    public static final String HOLOGRAM_PREFIX = "hologram:";
    public static final String ANDROID_SCRIPT_PREFIX = "android-script:";
    public static final String CARGO_FREQUENCY_PREFIX = "cargo-freq:";
    public static final String GPS_WAYPOINTS_PREFIX = "gps-waypoints:";
    public static final String MACHINE_OWNER_PREFIX = "machine-owner:";

    private final WorldPersistenceHooks hooks;

    public NamedWorldStorage(WorldPersistenceHooks hooks) {
        this.hooks = Objects.requireNonNull(hooks, "hooks");
    }

    public void saveBarrel(String locationKey, String contents) {
        hooks.save(BARREL_PREFIX + requireKey(locationKey), PersistedPayload.ofCurrent(contents));
    }

    public Optional<String> loadBarrel(String locationKey) {
        return hooks.load(BARREL_PREFIX + requireKey(locationKey)).map(PersistedPayload::data);
    }

    public boolean removeBarrel(String locationKey) {
        return hooks.remove(BARREL_PREFIX + requireKey(locationKey));
    }

    public void saveWarp(String name, String destination) {
        hooks.save(WARP_PREFIX + requireKey(name), PersistedPayload.ofCurrent(destination));
    }

    public Optional<String> loadWarp(String name) {
        return hooks.load(WARP_PREFIX + requireKey(name)).map(PersistedPayload::data);
    }

    public boolean removeWarp(String name) {
        return hooks.remove(WARP_PREFIX + requireKey(name));
    }

    public void saveBackpack(String backpackId, String contents) {
        hooks.save(BACKPACK_PREFIX + requireKey(backpackId), PersistedPayload.ofCurrent(contents));
    }

    public Optional<String> loadBackpack(String backpackId) {
        return hooks.load(BACKPACK_PREFIX + requireKey(backpackId)).map(PersistedPayload::data);
    }

    public boolean removeBackpack(String backpackId) {
        return hooks.remove(BACKPACK_PREFIX + requireKey(backpackId));
    }

    public void saveHologram(String locationKey, String textAndOffset) {
        hooks.save(HOLOGRAM_PREFIX + requireKey(locationKey), PersistedPayload.ofCurrent(textAndOffset));
    }

    public Optional<String> loadHologram(String locationKey) {
        return hooks.load(HOLOGRAM_PREFIX + requireKey(locationKey)).map(PersistedPayload::data);
    }

    public void saveAndroidScript(String locationKey, String scriptSource) {
        hooks.save(
                ANDROID_SCRIPT_PREFIX + requireKey(locationKey),
                PersistedPayload.ofCurrent(scriptSource));
    }

    public Optional<String> loadAndroidScript(String locationKey) {
        return hooks.load(ANDROID_SCRIPT_PREFIX + requireKey(locationKey)).map(PersistedPayload::data);
    }

    public void saveCargoFrequency(String locationKey, int frequency) {
        hooks.save(
                CARGO_FREQUENCY_PREFIX + requireKey(locationKey),
                PersistedPayload.ofCurrent(Integer.toString(Math.floorMod(frequency, 16))));
    }

    public Optional<Integer> loadCargoFrequency(String locationKey) {
        return hooks.load(CARGO_FREQUENCY_PREFIX + requireKey(locationKey))
                .map(PersistedPayload::data)
                .flatMap(raw -> {
                    try {
                        return Optional.of(Math.floorMod(Integer.parseInt(raw.trim()), 16));
                    } catch (NumberFormatException ex) {
                        return Optional.empty();
                    }
                });
    }

    public void saveGpsWaypoints(String ownerKey, String blob) {
        hooks.save(GPS_WAYPOINTS_PREFIX + requireKey(ownerKey), PersistedPayload.ofCurrent(blob));
    }

    public Optional<String> loadGpsWaypoints(String ownerKey) {
        return hooks.load(GPS_WAYPOINTS_PREFIX + requireKey(ownerKey)).map(PersistedPayload::data);
    }

    public void saveMachineOwner(String locationKey, String ownerUuid) {
        hooks.save(MACHINE_OWNER_PREFIX + requireKey(locationKey), PersistedPayload.ofCurrent(ownerUuid));
    }

    public Optional<String> loadMachineOwner(String locationKey) {
        return hooks.load(MACHINE_OWNER_PREFIX + requireKey(locationKey)).map(PersistedPayload::data);
    }

    private static String requireKey(String key) {
        Objects.requireNonNull(key, "key");
        if (key.isBlank()) {
            throw new IllegalArgumentException("key must not be blank");
        }
        return key.trim();
    }
}
