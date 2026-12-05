package io.github.imazere.slimefun.bridge.persistence;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.resources.Identifier;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.persistence.PersistedPayload;
import io.github.imazere.slimefun.api.persistence.WorldPersistenceHooks;

/**
 * SavedData mirror of {@link WorldPersistenceHooks} (barrel / warp / opaque keys).
 */
public final class WorldPersistenceSavedData extends SavedData {
    public static final Codec<WorldPersistenceSavedData> CODEC = RecordCodecBuilder.create(
            instance -> instance
                    .group(Codec.list(Entry.CODEC)
                            .fieldOf("entries")
                            .forGetter(WorldPersistenceSavedData::entries))
                    .apply(instance, WorldPersistenceSavedData::new));

    public static final SavedDataType<WorldPersistenceSavedData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(Slimefun.MOD_ID, "world_persistence"),
            WorldPersistenceSavedData::new,
            CODEC);

    private final Map<String, PersistedPayload> entries = new LinkedHashMap<>();

    public WorldPersistenceSavedData() {}

    public WorldPersistenceSavedData(List<Entry> entries) {
        Objects.requireNonNull(entries, "entries");
        for (Entry entry : entries) {
            this.entries.put(entry.key(), new PersistedPayload(entry.version(), entry.data()));
        }
    }

    public List<Entry> entries() {
        List<Entry> out = new ArrayList<>();
        for (Map.Entry<String, PersistedPayload> entry : entries.entrySet()) {
            out.add(new Entry(entry.getKey(), entry.getValue().version(), entry.getValue().data()));
        }
        return out;
    }

    public void pullFrom(WorldPersistenceHooks hooks) {
        Objects.requireNonNull(hooks, "hooks");
        entries.clear();
        for (Map.Entry<String, PersistedPayload> entry : hooks.snapshot().entrySet()) {
            entries.put(entry.getKey(), entry.getValue());
        }
        setDirty();
    }

    public void pushTo(WorldPersistenceHooks hooks) {
        Objects.requireNonNull(hooks, "hooks");
        hooks.loadSnapshot(Map.copyOf(entries));
    }

    public record Entry(String key, int version, String data) {
        public static final Codec<Entry> CODEC = RecordCodecBuilder.create(
                instance -> instance
                        .group(
                                Codec.STRING.fieldOf("key").forGetter(Entry::key),
                                Codec.INT.fieldOf("version").forGetter(Entry::version),
                                Codec.STRING.fieldOf("data").forGetter(Entry::data))
                        .apply(instance, Entry::new));

        public Entry {
            Objects.requireNonNull(key, "key");
            Objects.requireNonNull(data, "data");
        }
    }
}
