package io.github.imazere.slimefun.bridge.catalog;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.Objects;
import java.util.Set;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.catalog.gameplay.ArmorSetBindings;
import io.github.imazere.slimefun.api.catalog.gameplay.ArmorSetSpec;
import io.github.imazere.slimefun.api.catalog.gameplay.JetBootsSpec;
import io.github.imazere.slimefun.api.catalog.gameplay.JetpackSpec;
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
import net.minecraft.world.item.Items;

/**
 * Promotes high-traffic IngredientCatalog seeds into Minecraft BoundItem / BoundBlock /
 * BoundMachine registrations.
 *
 * <p>Catalog items are already materialized in {@link SlimefunApi#createDefault()}; this binder
 * uses {@link MinecraftItemBridge#bindMachine}/{@link MinecraftItemBridge#bindBlock}/
 * {@link MinecraftItemBridge#bindItem} (never re-registers into ItemRegistry).
 */
public final class CoreGameplayBindings {
    private static final Set<String> POTION_DRINK_PATHS = Set.of(
            "apple_juice",
            "carrot_juice",
            "melon_juice",
            "pumpkin_juice",
            "sweet_berry_juice",
            "glow_berry_juice",
            "golden_apple_juice",
            "christmas_milk",
            "christmas_chocolate_milk",
            "christmas_egg_nog",
            "christmas_apple_cider",
            "christmas_hot_chocolate",
            "medicine");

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
        Set<SlimefunItemId> equippableFirst = new HashSet<>();
        equippableFirst.addAll(ArmorSetSpec.effectProofIds(api));
        JetpackSpec.all().keySet().forEach(equippableFirst::add);
        JetBootsSpec.all().keySet().forEach(equippableFirst::add);

        for (SlimefunItemId id : equippableFirst) {
            pack.bindEquippable(api, bridge, id);
        }

        for (SlimefunItemId id : behaviors.machineIds()) {
            pack.bindMachine(api, bridge, id);
        }
        for (SlimefunItemId id : multiblocks.boundIds()) {
            pack.bindBlock(api, bridge, id);
        }
        for (String path : PLACEABLE_BLOCKS) {
            SlimefunItemId placeId = SlimefunItemId.parse("slimefun:" + path);
            if ("gold_24k_block".equals(path)) {
                pack.bindVanillaLikeBlock(api, bridge, placeId, net.minecraft.world.level.block.Blocks.GOLD_BLOCK);
            } else {
                pack.bindBlock(api, bridge, placeId);
            }
        }
        for (SlimefunItemId id : tools.toolIds()) {
            if (equippableFirst.contains(id)) {
                continue;
            }
            if (api.foods().get(id).isPresent()) {
                pack.bindFood(api, bridge, id);
            } else {
                pack.bindItem(api, bridge, id);
            }
        }
        for (SlimefunItemId id : materials.materialIds()) {
            if (equippableFirst.contains(id)) {
                continue;
            }
            String path = id.path();
            if ("flask_of_knowledge".equals(path)) {
                pack.bindKnowledgeFlask(api, bridge, id, net.minecraft.world.item.Items.GLASS_BOTTLE);
                continue;
            }
            if ("filled_flask_of_knowledge".equals(path)) {
                pack.bindKnowledgeFlask(api, bridge, id, net.minecraft.world.item.Items.EXPERIENCE_BOTTLE);
                continue;
            }
            if ("heavy_cream".equals(path)) {
                pack.bindKnowledgeFlask(api, bridge, id, net.minecraft.world.item.Items.SNOWBALL);
                continue;
            }
            if (isGoldCaratPath(path)) {
                pack.bindGoldCarat(api, bridge, id);
                continue;
            }
            if (api.foods().get(id).isPresent()) {
                pack.bindFood(api, bridge, id);
            } else {
                pack.bindItem(api, bridge, id);
            }
        }

        return pack;
    }

    /** Non-multiblock placeables without MachineDefinition (building / GPS / spawner blocks). */
    private static final List<String> PLACEABLE_BLOCKS = List.of(
            "wither_proof_glass",
            "wither_proof_obsidian",
            "elevator_plate",
            "reinforced_spawner",
            "ancient_pedestal",
            "gold_24k_block",
            "hardened_glass",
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

    private void bindVanillaLikeBlock(
            SlimefunApi api,
            MinecraftItemBridge bridge,
            SlimefunItemId id,
            net.minecraft.world.level.block.Block prototype) {
        if (bridge.isBound(id)) {
            return;
        }
        SlimefunItem item = api.items()
                .get(id)
                .orElseThrow(() -> new IllegalStateException("Missing catalog item for bindVanillaLikeBlock: " + id));
        bridge.bindBlockLike(item, prototype);
        boundBlocks.add(id);
    }

    private static boolean isGoldCaratPath(String path) {
        return path.startsWith("gold_") && path.endsWith("k");
    }

    private void bindGoldCarat(SlimefunApi api, MinecraftItemBridge bridge, SlimefunItemId id) {
        if (bridge.isBound(id)) {
            return;
        }
        SlimefunItem item = api.items()
                .get(id)
                .orElseThrow(() -> new IllegalStateException("Missing catalog item for bindGoldCarat: " + id));
        bridge.bindItemLike(item, net.minecraft.world.item.Items.GOLD_INGOT);
        boundItems.add(id);
    }

    private void bindKnowledgeFlask(
            SlimefunApi api,
            MinecraftItemBridge bridge,
            SlimefunItemId id,
            net.minecraft.world.item.Item prototype) {
        if (bridge.isBound(id)) {
            return;
        }
        SlimefunItem item = api.items()
                .get(id)
                .orElseThrow(() -> new IllegalStateException("Missing catalog item for bindKnowledgeFlask: " + id));
        bridge.bindItemLike(item, prototype);
        boundItems.add(id);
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

    private void bindEquippable(SlimefunApi api, MinecraftItemBridge bridge, SlimefunItemId id) {
        if (bridge.isBound(id)) {
            return;
        }
        EquipmentSlot slot = equippableSlot(id);
        SlimefunItem item = api.items()
                .get(id)
                .orElseThrow(() -> new IllegalStateException("Missing catalog item for bindEquippable: " + id));
        bridge.bindArmor(item, slot, canGlideChest(id));
        boundItems.add(id);
    }

    private static boolean canGlideChest(SlimefunItemId id) {
        String path = id.path();
        return "bee_wings".equals(path)
                || "infused_elytra".equals(path)
                || "soulbound_elytra".equals(path);
    }

    private static EquipmentSlot equippableSlot(SlimefunItemId id) {
        if (JetBootsSpec.isJetBoots(id)) {
            return EquipmentSlot.FEET;
        }
        if (JetpackSpec.isJetpack(id)) {
            return EquipmentSlot.CHEST;
        }
        ArmorSetSpec spec = ArmorSetSpec.get(id).orElseThrow();
        return switch (spec.slot()) {
            case HEAD -> EquipmentSlot.HEAD;
            case CHEST -> EquipmentSlot.CHEST;
            case LEGS -> EquipmentSlot.LEGS;
            case FEET -> EquipmentSlot.FEET;
        };
    }

    private void bindFood(SlimefunApi api, MinecraftItemBridge bridge, SlimefunItemId id) {
        if (bridge.isBound(id)) {
            return;
        }
        SlimefunItem item = api.items()
                .get(id)
                .orElseThrow(() -> new IllegalStateException("Missing catalog item for bindFood: " + id));
        io.github.imazere.slimefun.api.food.FoodComponent food = api.foods()
                .get(id)
                .orElseThrow(() -> new IllegalStateException("Missing food component: " + id));
        if (POTION_DRINK_PATHS.contains(id.path())) {
            bridge.bindPotionDrink(item, food);
        } else {
            bridge.bindFood(item, food);
        }
        boundItems.add(id);
    }
}
