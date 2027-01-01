package io.github.imazere.slimefun.bridge.item;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BottleItem;
import net.minecraft.world.item.ExperienceBottleItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SnowballItem;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import io.github.imazere.slimefun.api.food.FoodComponent;
import io.github.imazere.slimefun.api.item.ItemRegistry;
import io.github.imazere.slimefun.api.item.SlimefunItem;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.bridge.machine.MachineBlock;
import io.github.imazere.slimefun.registry.ModBlockEntities;

/**
 * Minimal binder from {@link SlimefunItem} definitions to NeoForge {@link Item}/{@link Block}
 * deferred registration.
 *
 * <p>Only IDs whose namespace matches the deferred registers' namespace can be bound. Call during
 * mod construction (before {@code RegisterEvent}).
 */
public final class MinecraftItemBridge {
    private final String namespace;
    private final DeferredRegister.Items items;
    private final DeferredRegister.Blocks blocks;
    private final Map<SlimefunItemId, MinecraftItemBinding> bindings = new LinkedHashMap<>();
    private final Consumer<DeferredBlock<? extends Block>> machineBlockCollector;

    public MinecraftItemBridge(
            String namespace, DeferredRegister.Items items, DeferredRegister.Blocks blocks) {
        this(namespace, items, blocks, ModBlockEntities::addMachineBlock);
    }

    /**
     * @param machineBlockCollector receives each machine block deferred holder so a
     *     {@link net.minecraft.world.level.block.entity.BlockEntityType} can include them
     */
    public MinecraftItemBridge(
            String namespace,
            DeferredRegister.Items items,
            DeferredRegister.Blocks blocks,
            Consumer<DeferredBlock<? extends Block>> machineBlockCollector) {
        this.namespace = Objects.requireNonNull(namespace, "namespace");
        this.items = Objects.requireNonNull(items, "items");
        this.blocks = Objects.requireNonNull(blocks, "blocks");
        this.machineBlockCollector =
                Objects.requireNonNull(machineBlockCollector, "machineBlockCollector");
    }

    public String namespace() {
        return namespace;
    }

    /**
     * Registers {@code item} into the Slimefun registry and binds a NeoForge item (no block).
     */
    public MinecraftItemBinding registerBoundItem(ItemRegistry registry, SlimefunItem item) {
        Objects.requireNonNull(registry, "registry").register(item);
        return bindItem(item);
    }

    /**
     * Registers {@code item} into the Slimefun registry and binds a NeoForge block + block item.
     */
    public MinecraftItemBinding registerBoundBlock(ItemRegistry registry, SlimefunItem item) {
        Objects.requireNonNull(registry, "registry").register(item);
        return bindBlock(item);
    }

    /**
     * Registers {@code item} and binds a {@link MachineBlock} that hosts a machine BlockEntity.
     */
    public MinecraftItemBinding registerBoundMachine(ItemRegistry registry, SlimefunItem item) {
        Objects.requireNonNull(registry, "registry").register(item);
        return bindMachine(item);
    }

    /**
     * Registers armor with vanilla {@link DataComponents#EQUIPPABLE} so it can occupy an armor slot.
     */
    public MinecraftItemBinding registerBoundArmor(
            ItemRegistry registry, SlimefunItem item, EquipmentSlot slot) {
        Objects.requireNonNull(registry, "registry").register(item);
        return bindArmor(item, slot);
    }

    /**
     * Binds an already-registered Slimefun item to a NeoForge {@link Item} only.
     */
    public synchronized MinecraftItemBinding bindItem(SlimefunItem item) {
        SlimefunItemId id = requireBindable(item);
        ensureUnbound(id);
        DeferredItem<Item> deferred = items.registerSimpleItem(id.path());
        MinecraftItemBinding binding = MinecraftItemBinding.itemOnly(id, deferred);
        bindings.put(id, binding);
        return binding;
    }

    /** Binds a Slimefun item using {@code prototype}'s item class when supported (experience bottle). */
    public synchronized MinecraftItemBinding bindItemLike(SlimefunItem item, Item prototype) {
        Objects.requireNonNull(prototype, "prototype");
        SlimefunItemId id = requireBindable(item);
        ensureUnbound(id);
        DeferredItem<Item> deferred;
        if (prototype instanceof ExperienceBottleItem) {
            deferred = items.registerItem(id.path(), ExperienceBottleItem::new, Item.Properties::new);
        } else if (prototype == Items.GLASS_BOTTLE) {
            deferred = items.registerItem(id.path(), BottleItem::new, p -> p.stacksTo(8));
        } else if (prototype == Items.SNOWBALL) {
            deferred = items.registerItem(id.path(), SnowballItem::new, p -> p.stacksTo(8));
        } else {
            deferred = items.registerSimpleItem(id.path());
        }
        MinecraftItemBinding binding = MinecraftItemBinding.itemOnly(id, deferred);
        bindings.put(id, binding);
        return binding;
    }

    /** Binds a Slimefun food with vanilla {@link FoodProperties} / {@link Consumable} so eating works. */
    public synchronized MinecraftItemBinding bindFood(SlimefunItem item, FoodComponent food) {
        SlimefunItemId id = requireBindable(item);
        ensureUnbound(id);
        FoodProperties.Builder props =
                new FoodProperties.Builder()
                        .nutrition(food.nutrition())
                        .saturationModifier(food.saturation());
        if (food.alwaysEdible()) {
            props.alwaysEdible();
        }
        Consumable consumable =
                Consumable.builder().consumeSeconds(food.consumeSeconds()).build();
        DeferredItem<Item> deferred = items.registerItem(
                id.path(),
                Item::new,
                p -> p.component(DataComponents.FOOD, props.build())
                        .component(DataComponents.CONSUMABLE, consumable));
        MinecraftItemBinding binding = MinecraftItemBinding.itemOnly(id, deferred);
        bindings.put(id, binding);
        return binding;
    }

    /**
     * Binds a Slimefun drink modeled after {@link net.minecraft.world.item.Items#POTION}: fast
     * consumable, nutrition 0, always edible (upstream juice / medicine).
     */
    public synchronized MinecraftItemBinding bindPotionDrink(SlimefunItem item, FoodComponent food) {
        SlimefunItemId id = requireBindable(item);
        ensureUnbound(id);
        Objects.requireNonNull(food, "food");
        Component displayName = Component.literal(item.getDisplayName());
        PotionDrinkProfiles.Profile profile = PotionDrinkProfiles.forPath(id.path())
                .orElseThrow(() -> new IllegalStateException("Missing potion drink profile: " + id));
        PotionContents contents =
                new PotionContents(java.util.Optional.empty(), java.util.Optional.of(profile.customColorArgb()), java.util.List.of(), java.util.Optional.empty());
        DeferredItem<Item> deferred = items.registerItem(
                id.path(),
                properties -> new SlimefunPotionDrinkItem(properties, displayName),
                p -> p.stacksTo(1)
                        .component(DataComponents.POTION_CONTENTS, contents)
                        .component(DataComponents.CONSUMABLE, Consumables.DEFAULT_DRINK)
                        .usingConvertsTo(Items.GLASS_BOTTLE));
        MinecraftItemBinding binding = MinecraftItemBinding.itemOnly(id, deferred);
        bindings.put(id, binding);
        return binding;
    }

    /**
     * Binds an already-registered Slimefun item to an equippable {@link Item}.
     */
    public synchronized MinecraftItemBinding bindArmor(SlimefunItem item, EquipmentSlot slot) {
        return bindArmor(item, slot, false);
    }

    public synchronized MinecraftItemBinding bindArmor(
            SlimefunItem item, EquipmentSlot slot, boolean canGlide) {
        SlimefunItemId id = requireBindable(item);
        ensureUnbound(id);
        Equippable.Builder builder = Equippable.builder(Objects.requireNonNull(slot, "slot"));
        if (canGlide) {
            builder.setEquipSound(SoundEvents.ARMOR_EQUIP_ELYTRA)
                    .setAsset(EquipmentAssets.ELYTRA)
                    .setDamageOnHurt(false);
        }
        Equippable equippable = builder.build();
        DeferredItem<Item> deferred = items.registerItem(
                id.path(),
                Item::new,
                props -> {
                    var itemProps = props.stacksTo(1).component(DataComponents.EQUIPPABLE, equippable);
                    if (canGlide) {
                        itemProps = itemProps.component(DataComponents.GLIDER, Unit.INSTANCE);
                    }
                    return itemProps;
                });
        MinecraftItemBinding binding = MinecraftItemBinding.itemOnly(id, deferred);
        bindings.put(id, binding);
        return binding;
    }

    /**
     * Binds an already-registered Slimefun item to a NeoForge {@link Block} and matching
     * {@link BlockItem}.
     */
    public synchronized MinecraftItemBinding bindBlock(SlimefunItem item) {
        SlimefunItemId id = requireBindable(item);
        ensureUnbound(id);
        DeferredBlock<Block> deferredBlock = blocks.registerSimpleBlock(id.path());
        DeferredItem<BlockItem> deferredItem = items.registerSimpleBlockItem(deferredBlock);
        MinecraftItemBinding binding = MinecraftItemBinding.blockAndItem(id, deferredBlock, deferredItem);
        bindings.put(id, binding);
        return binding;
    }

    /** Binds a placeable using vanilla block behaviour (e.g. gold block for {@code gold_24k_block}). */
    public synchronized MinecraftItemBinding bindBlockLike(SlimefunItem item, Block prototype) {
        Objects.requireNonNull(prototype, "prototype");
        SlimefunItemId id = requireBindable(item);
        ensureUnbound(id);
        DeferredBlock<Block> deferredBlock = blocks.registerBlock(
                id.path(),
                Block::new,
                () -> BlockBehaviour.Properties.ofFullCopy(prototype));
        DeferredItem<BlockItem> deferredItem = items.registerSimpleBlockItem(deferredBlock);
        MinecraftItemBinding binding = MinecraftItemBinding.blockAndItem(id, deferredBlock, deferredItem);
        bindings.put(id, binding);
        return binding;
    }

    /**
     * Binds an already-registered Slimefun item to a {@link MachineBlock} + block item and records
     * the block for the shared machine BlockEntity type.
     */
    public synchronized MinecraftItemBinding bindMachine(SlimefunItem item) {
        SlimefunItemId id = requireBindable(item);
        ensureUnbound(id);
        DeferredBlock<MachineBlock> deferredBlock = blocks.registerBlock(
                id.path(),
                properties -> new MachineBlock(properties, id),
                MinecraftItemBridge::defaultMachineProperties);
        machineBlockCollector.accept(deferredBlock);
        DeferredItem<BlockItem> deferredItem = items.registerSimpleBlockItem(deferredBlock);
        MinecraftItemBinding binding = MinecraftItemBinding.blockAndItem(id, deferredBlock, deferredItem);
        bindings.put(id, binding);
        return binding;
    }

    public synchronized Optional<MinecraftItemBinding> get(SlimefunItemId id) {
        return Optional.ofNullable(bindings.get(Objects.requireNonNull(id, "id")));
    }

    public synchronized boolean isBound(SlimefunItemId id) {
        return bindings.containsKey(Objects.requireNonNull(id, "id"));
    }

    public synchronized Collection<MinecraftItemBinding> all() {
        return Collections.unmodifiableCollection(bindings.values());
    }

    public synchronized int size() {
        return bindings.size();
    }

    private static BlockBehaviour.Properties defaultMachineProperties() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .strength(2.5F, 6.0F)
                .requiresCorrectToolForDrops()
                .sound(SoundType.METAL);
    }

    private SlimefunItemId requireBindable(SlimefunItem item) {
        Objects.requireNonNull(item, "item");
        SlimefunItemId id = item.getId();
        if (!namespace.equals(id.namespace())) {
            throw new IllegalArgumentException(
                    "Cannot bind id " + id + " to deferred registers for namespace '" + namespace + "'");
        }
        return id;
    }

    private void ensureUnbound(SlimefunItemId id) {
        if (bindings.containsKey(id)) {
            throw new IllegalStateException("Already bound to Minecraft registries: " + id);
        }
    }
}
