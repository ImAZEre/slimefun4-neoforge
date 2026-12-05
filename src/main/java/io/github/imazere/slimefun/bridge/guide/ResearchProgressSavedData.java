package io.github.imazere.slimefun.bridge.guide;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import io.github.imazere.slimefun.Slimefun;
import io.github.imazere.slimefun.api.guide.ResearchProgressStore;
import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * World SavedData mirror of {@link ResearchProgressStore}.
 */
public final class ResearchProgressSavedData extends SavedData {
    public static final Codec<ResearchProgressSavedData> CODEC = RecordCodecBuilder.create(
            instance -> instance
                    .group(Codec.list(PlayerEntry.CODEC)
                            .fieldOf("players")
                            .forGetter(ResearchProgressSavedData::entries))
                    .apply(instance, ResearchProgressSavedData::new));

    public static final SavedDataType<ResearchProgressSavedData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(Slimefun.MOD_ID, "research_progress"),
            ResearchProgressSavedData::new,
            CODEC);

    private final Map<UUID, Set<SlimefunItemId>> players = new LinkedHashMap<>();

    public ResearchProgressSavedData() {}

    public ResearchProgressSavedData(List<PlayerEntry> entries) {
        Objects.requireNonNull(entries, "entries");
        for (PlayerEntry entry : entries) {
            players.put(entry.playerId(), new LinkedHashSet<>(entry.researches()));
        }
    }

    public List<PlayerEntry> entries() {
        List<PlayerEntry> out = new ArrayList<>();
        for (Map.Entry<UUID, Set<SlimefunItemId>> entry : players.entrySet()) {
            out.add(new PlayerEntry(entry.getKey(), List.copyOf(entry.getValue())));
        }
        return out;
    }

    public void pullFrom(ResearchProgressStore store) {
        Objects.requireNonNull(store, "store");
        players.clear();
        for (Map.Entry<UUID, Set<SlimefunItemId>> entry : store.snapshot().entrySet()) {
            players.put(entry.getKey(), new LinkedHashSet<>(entry.getValue()));
        }
        setDirty();
    }

    public void pushTo(ResearchProgressStore store) {
        Objects.requireNonNull(store, "store");
        Map<UUID, Set<SlimefunItemId>> snapshot = new LinkedHashMap<>();
        for (Map.Entry<UUID, Set<SlimefunItemId>> entry : players.entrySet()) {
            snapshot.put(entry.getKey(), Set.copyOf(entry.getValue()));
        }
        store.loadSnapshot(snapshot);
    }

    public record PlayerEntry(UUID playerId, List<SlimefunItemId> researches) {
        public static final Codec<PlayerEntry> CODEC = RecordCodecBuilder.create(
                instance -> instance
                        .group(
                                UUIDUtil.STRING_CODEC.fieldOf("player").forGetter(PlayerEntry::playerId),
                                Codec.list(Codec.STRING.xmap(SlimefunItemId::parse, Object::toString))
                                        .fieldOf("researches")
                                        .forGetter(PlayerEntry::researches))
                        .apply(instance, PlayerEntry::new));

        public PlayerEntry {
            Objects.requireNonNull(playerId, "playerId");
            researches = List.copyOf(Objects.requireNonNull(researches, "researches"));
        }
    }
}
