package io.github.imazere.slimefun.api.worldgen;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import io.github.imazere.slimefun.api.item.SlimefunItemId;

/**
 * Registers ore / plant / structure feature definitions for later NeoForge worldgen wiring.
 */
public final class WorldgenRegistry {
    private final Map<SlimefunItemId, OreFeatureDefinition> ores = new LinkedHashMap<>();
    private final Map<SlimefunItemId, PlantFeatureDefinition> plants = new LinkedHashMap<>();
    private final Map<SlimefunItemId, StructureFeatureDefinition> structures = new LinkedHashMap<>();

    public synchronized OreFeatureDefinition registerOre(OreFeatureDefinition definition) {
        Objects.requireNonNull(definition, "definition");
        if (ores.containsKey(definition.id())) {
            throw new IllegalStateException("Ore feature already registered: " + definition.id());
        }
        ores.put(definition.id(), definition);
        return definition;
    }

    public synchronized PlantFeatureDefinition registerPlant(PlantFeatureDefinition definition) {
        Objects.requireNonNull(definition, "definition");
        if (plants.containsKey(definition.id())) {
            throw new IllegalStateException("Plant feature already registered: " + definition.id());
        }
        plants.put(definition.id(), definition);
        return definition;
    }

    public synchronized StructureFeatureDefinition registerStructure(
            StructureFeatureDefinition definition) {
        Objects.requireNonNull(definition, "definition");
        if (structures.containsKey(definition.id())) {
            throw new IllegalStateException(
                    "Structure feature already registered: " + definition.id());
        }
        structures.put(definition.id(), definition);
        return definition;
    }

    public synchronized Optional<OreFeatureDefinition> getOre(SlimefunItemId id) {
        return Optional.ofNullable(ores.get(Objects.requireNonNull(id, "id")));
    }

    public synchronized Optional<PlantFeatureDefinition> getPlant(SlimefunItemId id) {
        return Optional.ofNullable(plants.get(Objects.requireNonNull(id, "id")));
    }

    public synchronized Optional<StructureFeatureDefinition> getStructure(SlimefunItemId id) {
        return Optional.ofNullable(structures.get(Objects.requireNonNull(id, "id")));
    }

    public synchronized Collection<OreFeatureDefinition> ores() {
        return Collections.unmodifiableCollection(ores.values());
    }

    public synchronized Collection<PlantFeatureDefinition> plants() {
        return Collections.unmodifiableCollection(plants.values());
    }

    public synchronized Collection<StructureFeatureDefinition> structures() {
        return Collections.unmodifiableCollection(structures.values());
    }

    public synchronized int oreCount() {
        return ores.size();
    }

    public synchronized int plantCount() {
        return plants.size();
    }

    public synchronized int structureCount() {
        return structures.size();
    }

    public synchronized int size() {
        return ores.size() + plants.size() + structures.size();
    }
}
