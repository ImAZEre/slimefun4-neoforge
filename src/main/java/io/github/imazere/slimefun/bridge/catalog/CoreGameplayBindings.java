package io.github.imazere.slimefun.bridge.catalog;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.catalog.gameplay.ArmorSetBindings;
import io.github.imazere.slimefun.api.catalog.gameplay.ArmorSetSpec;
import io.github.imazere.slimefun.api.catalog.gameplay.CoreMachineBehaviors;
import io.github.imazere.slimefun.api.catalog.gameplay.CoreMachineMenus;
import io.github.imazere.slimefun.api.catalog.gameplay.CoreMaterialBindings;
import io.github.imazere.slimefun.api.catalog.gameplay.CoreMultiblockBindings;
import io.github.imazere.slimefun.api.catalog.gameplay.CoreToolListeners;
import io.github.imazere.slimefun.api.catalog.gameplay.GeoScanBindings;
import io.github.imazere.slimefun.api.catalog.gameplay.OrganicFertilizerBindings;
import io.github.imazere.slimefun.api.catalog.gameplay.RuneItemBindings;
import io.github.imazere.slimefun.api.catalog.gameplay.ToolWorldBindings;
import io.github.imazere.slimefun.api.catalog.gameplay.WearableGameplayBindings;
import io.github.imazere.slimefun.api.item.SlimefunItem;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.bridge.item.MinecraftItemBridge;

import net.minecraft.world.entity.EquipmentSlot;

/**
 * Promotes high-traffic IngredientCatalog seeds into Minecraft BoundItem / BoundBlock /
 * BoundMachine registrations.
 *
 * <p>Catalog items are already materialized in {@link SlimefunApi#createDefault()}; this binder
 * uses {@link MinecraftItemBridge#bindMachine}/{@link MinecraftItemBridge#bindBlock}/
 * {@link MinecraftItemBridge#bindItem} (never re-registers into ItemRegistry).
 */
public final class CoreGameplayBindings {
    private final List<SlimefunItemId> boundMachines = new ArrayList<>();
    private final List<SlimefunItemId> boundBlocks = new ArrayList<>();
    private final List<SlimefunItemId> boundItems = new ArrayList<>();

    public List<SlimefunItemId> boundMachines() {
        return Collections.unmodifiableList(boundMachines);
    }

    public List<SlimefunItemId> boundBlocks() {
        return Collections.unmodifiableList(boundBlocks);
    }

    public List<SlimefunItemId> boundItems() {
        return Collections.unmodifiableList(boundItems);
    }

    public int totalBound() {
        return boundMachines.size() + boundBlocks.size() + boundItems.size();
    }

    public static CoreGameplayBindings apply(SlimefunApi api, MinecraftItemBridge bridge) {
        Objects.requireNonNull(api, "api");
        Objects.requireNonNull(bridge, "bridge");

        ArmorSetBindings.register(api);
        CoreMachineBehaviors behaviors = CoreMachineBehaviors.register(api);
        CoreMachineMenus.register(api);
        CoreMultiblockBindings multiblocks = CoreMultiblockBindings.register(api);
        CoreToolListeners tools = CoreToolListeners.register(api);
        GeoScanBindings.register(api);
        OrganicFertilizerBindings.register(api);
        ToolWorldBindings.register(api);
        WearableGameplayBindings.register(api);
        RuneItemBindings.register(api);
        CoreMaterialBindings materials = CoreMaterialBindings.create();

        CoreGameplayBindings pack = new CoreGameplayBindings();

        for (SlimefunItemId id : behaviors.machineIds()) {
            pack.bindMachine(api, bridge, id);
        }
        for (SlimefunItemId id : multiblocks.boundIds()) {
            pack.bindBlock(api, bridge, id);
        }
        for (String path : PLACEABLE_BLOCKS) {
            pack.bindBlock(api, bridge, SlimefunItemId.parse("slimefun:" + path));
        }
        for (SlimefunItemId id : tools.toolIds()) {
            pack.bindItem(api, bridge, id);
        }
        for (SlimefunItemId id : materials.materialIds()) {
            pack.bindItem(api, bridge, id);
        }
        for (SlimefunItemId id : ArmorSetSpec.effectProofIds(api)) {
            pack.bindArmor(api, bridge, id);
        }

        return pack;
    }

    /** Non-multiblock placeables without MachineDefinition (building / GPS / spawner blocks). */
    private static final List<String> PLACEABLE_BLOCKS = List.of(
            "wither_proof_glass",
            "wither_proof_obsidian",
            "elevator_plate",
            "broken_spawner",
            "reinforced_spawner",
            "ancient_pedestal",
            "gold_24k_block",
            "hardened_glass",
            "magical_glass",
            "rainbow_clay",
            "rainbow_clay_halloween",
            "rainbow_clay_valentine",
            "rainbow_clay_xmas",
            "rainbow_concrete",
            "rainbow_concrete_halloween",
            "rainbow_concrete_valentine",
            "rainbow_concrete_xmas",
            "rainbow_glass",
            "rainbow_glass_halloween",
            "rainbow_glass_pane",
            "rainbow_glass_pane_halloween",
            "rainbow_glass_pane_valentine",
            "rainbow_glass_pane_xmas",
            "rainbow_glass_valentine",
            "rainbow_glass_xmas",
            "rainbow_glazed_terracotta",
            "rainbow_glazed_terracotta_halloween",
            "rainbow_glazed_terracotta_valentine",
            "rainbow_glazed_terracotta_xmas",
            "rainbow_leather",
            "rainbow_wool",
            "rainbow_wool_halloween",
            "rainbow_wool_valentine",
            "rainbow_wool_xmas");

    private void bindMachine(SlimefunApi api, MinecraftItemBridge bridge, SlimefunItemId id) {
        if (bridge.isBound(id)) {
            return;
        }
        SlimefunItem item = api.items()
                .get(id)
                .orElseThrow(() -> new IllegalStateException("Missing catalog item for bindMachine: " + id));
        bridge.bindMachine(item);
        boundMachines.add(id);
    }

    private void bindBlock(SlimefunApi api, MinecraftItemBridge bridge, SlimefunItemId id) {
        if (bridge.isBound(id)) {
            return;
        }
        SlimefunItem item = api.items()
                .get(id)
                .orElseThrow(() -> new IllegalStateException("Missing catalog item for bindBlock: " + id));
        bridge.bindBlock(item);
        boundBlocks.add(id);
    }

    private void bindItem(SlimefunApi api, MinecraftItemBridge bridge, SlimefunItemId id) {
        if (bridge.isBound(id)) {
            return;
        }
        SlimefunItem item = api.items()
                .get(id)
                .orElseThrow(() -> new IllegalStateException("Missing catalog item for bindItem: " + id));
        bridge.bindItem(item);
        boundItems.add(id);
    }

    private void bindArmor(SlimefunApi api, MinecraftItemBridge bridge, SlimefunItemId id) {
        if (bridge.isBound(id)) {
            return;
        }
        ArmorSetSpec spec = ArmorSetSpec.get(id).orElseThrow();
        SlimefunItem item = api.items()
                .get(id)
                .orElseThrow(() -> new IllegalStateException("Missing catalog item for bindArmor: " + id));
        EquipmentSlot slot =
                switch (spec.slot()) {
                    case HEAD -> EquipmentSlot.HEAD;
                    case CHEST -> EquipmentSlot.CHEST;
                    case LEGS -> EquipmentSlot.LEGS;
                    case FEET -> EquipmentSlot.FEET;
                };
        bridge.registerBoundArmor(api.items(), item, slot);
        boundItems.add(id);
    }
}
