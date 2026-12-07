package io.github.imazere.slimefun;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.energy.EnergyNodeType;
import io.github.imazere.slimefun.api.item.SlimefunItem;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.api.inventory.BlockMenuPreset;
import io.github.imazere.slimefun.api.inventory.MenuSlotRole;
import io.github.imazere.slimefun.api.machine.MachineDefinition;
import io.github.imazere.slimefun.api.multiblock.MultiblockDefinition;
import io.github.imazere.slimefun.api.multiblock.MultiblockPattern;
import io.github.imazere.slimefun.api.multiblock.StructureBlockMatcher;
import io.github.imazere.slimefun.api.recipe.RecipeType;
import io.github.imazere.slimefun.api.recipe.SlimefunRecipe;
import io.github.imazere.slimefun.api.recipe.RecipeIngredient;
import io.github.imazere.slimefun.api.guide.Research;
import io.github.imazere.slimefun.api.guide.ItemGroup;
import io.github.imazere.slimefun.api.combat.DamageType;
import io.github.imazere.slimefun.api.combat.ProjectileDefinition;
import io.github.imazere.slimefun.api.fluid.FluidStack;
import io.github.imazere.slimefun.api.fluid.FluidTank;
import io.github.imazere.slimefun.api.food.FoodComponent;
import io.github.imazere.slimefun.api.food.FoodEffect;
import io.github.imazere.slimefun.api.network.NetworkChannelType;
import io.github.imazere.slimefun.api.network.WirelessEndpoint;
import io.github.imazere.slimefun.api.machine.MachineLocation;
import io.github.imazere.slimefun.api.altar.AncientAltarRitual;
import io.github.imazere.slimefun.api.worldgen.OreFeatureDefinition;
import io.github.imazere.slimefun.api.worldgen.StructureFeatureDefinition;
import io.github.imazere.slimefun.api.world.FluidKind;
import io.github.imazere.slimefun.api.world.StaticWorldEnvironmentView;
import io.github.imazere.slimefun.bridge.catalog.CoreGameplayBindings;
import io.github.imazere.slimefun.bridge.command.SlimefunCommands;
import io.github.imazere.slimefun.bridge.energy.EnergyNetworkFeBridge;
import io.github.imazere.slimefun.bridge.fluid.FluidNetworkCapBridge;
import io.github.imazere.slimefun.bridge.fluid.PortableFluidGameEvents;
import io.github.imazere.slimefun.bridge.guide.GuideGameEvents;
import io.github.imazere.slimefun.bridge.item.MinecraftItemBridge;
import io.github.imazere.slimefun.registry.ModBlockEntities;
import io.github.imazere.slimefun.registry.ModBlocks;
import io.github.imazere.slimefun.registry.ModDataComponents;
import io.github.imazere.slimefun.registry.ModFeatureTypes;
import io.github.imazere.slimefun.registry.ModItems;
import io.github.imazere.slimefun.registry.ModMenuTypes;
import io.github.imazere.slimefun.api.inventory.LogicalItemStack;

/**
 * NeoForge entry point for Slimefun (core).
 *
 * <p>Hosts the public {@link SlimefunApi} facade and gameplay bridges (Minecraft item/block
 * binding, machine place→BE wiring, FE energy, list-items command).
 */
@Mod(Slimefun.MOD_ID)
public class Slimefun {
    public static final String MOD_ID = "slimefun";
    public static final Logger LOGGER = LogUtils.getLogger();

    private static Slimefun instance;

    private final SlimefunApi api;
    private final MinecraftItemBridge itemBridge;
    private final EnergyNetworkFeBridge energyFeBridge;
    private final FluidNetworkCapBridge fluidCapBridge;

    public Slimefun(IEventBus modEventBus, ModContainer modContainer) {
        instance = this;
        this.api = SlimefunApi.createDefault();
        this.itemBridge = new MinecraftItemBridge(MOD_ID, ModItems.ITEMS, ModBlocks.BLOCKS);
        this.energyFeBridge = new EnergyNetworkFeBridge(api.energy());
        this.fluidCapBridge = new FluidNetworkCapBridge(api.fluids());

        ModBlocks.BLOCKS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITY_TYPES.register(modEventBus);
        ModFeatureTypes.FEATURE_TYPES.register(modEventBus);
        ModDataComponents.DATA_COMPONENTS.register(modEventBus);
        ModMenuTypes.MENU_TYPES.register(modEventBus);
        NeoForge.EVENT_BUS.addListener(SlimefunCommands::onRegisterCommands);

        registerBridgeSamples();
        CoreGameplayBindings coreGameplay = CoreGameplayBindings.apply(api, itemBridge);
        io.github.imazere.slimefun.bridge.machine.WorldMachineActionHooks.install();

        LOGGER.info(
                "Slimefun NeoForge loaded (items={}, bindings={}, machines={}, menus={}, multiblocks={}, listeners={}, groups={}, researches={}, recipes={}, fluids={}, combat={}, foods={}, wireless={}, storage={}, worldgen={}, catalog={}, coreGameplay={}, mod id: {})",
                api.items().size(),
                itemBridge.size(),
                api.machineDefinitions().size(),
                api.menus().presetCount(),
                api.multiblocks().size(),
                api.listeners().itemUseListenerCount()
                        + api.listeners().blockInteractListenerCount()
                        + api.listeners().breakListenerCount(),
                api.guide().itemGroups().size(),
                api.guide().researches().size(),
                api.recipes().size(),
                api.fluids().tankCount(),
                api.combat().projectileCount(),
                api.foods().size(),
                api.wireless().endpointCount(),
                api.storage().size(),
                api.worldgen().size(),
                api.catalog().size(),
                coreGameplay.totalBound(),
                MOD_ID);
    }

    /**
     * Registers sample item/block/machine bindings so registry + place wiring are exercised before
     * addon wave content arrives.
     */
    private void registerBridgeSamples() {
        SlimefunItem guideBook =
                new SlimefunItem(GuideGameEvents.GUIDE_ID, "Slimefun Guide");
        itemBridge.registerBoundItem(api.items(), guideBook);

        SlimefunItem marker = new SlimefunItem(
                SlimefunItemId.parse("slimefun:bridge_marker"), "Bridge Marker");
        marker.setWikiUrl("https://github.com/Slimefun/Slimefun4/wiki");
        itemBridge.registerBoundBlock(api.items(), marker);

        SlimefunItem dust = new SlimefunItem(
                SlimefunItemId.parse("slimefun:bridge_dust"), "Bridge Dust");
        itemBridge.registerBoundItem(api.items(), dust);

        SlimefunItemId generatorId = SlimefunItemId.parse("slimefun:bridge_generator");
        SlimefunItem generator = new SlimefunItem(generatorId, "Bridge Generator");
        api.machineDefinitions()
                .register(MachineDefinition.builder(generatorId)
                        .energy(EnergyNodeType.GENERATOR, 1_000L)
                        .logic(ctx -> () -> {
                            long inserted = ctx.requireEnergy().insert(10L);
                            return inserted > 0 ? 1 : 0;
                        })
                        .build());
        api.menus()
                .registerPreset(BlockMenuPreset.builder(generatorId)
                        .title("Bridge Generator")
                        .rows(3)
                        .inputSlots(10, 11, 12)
                        .outputSlots(14, 15, 16)
                        .slot(13, MenuSlotRole.DECORATION)
                        .build());
        itemBridge.registerBoundMachine(api.items(), generator);

        SlimefunItemId tankId = SlimefunItemId.parse("slimefun:bridge_tank");
        SlimefunItem tankItem = new SlimefunItem(tankId, "Bridge Tank");
        api.machineDefinitions()
                .register(MachineDefinition.builder(tankId)
                        .fluidTank(16_000L, "minecraft:water")
                        .logic(ctx -> () -> {
                            // Env-aware sample: fill slowly when raining or adjacent to water.
                            var env = ctx.environment().orElse(null);
                            if (env == null) {
                                return 0;
                            }
                            int x = ctx.location().x().orElse(0);
                            int y = ctx.location().y().orElse(64);
                            int z = ctx.location().z().orElse(0);
                            if (env.isRaining() || env.countAdjacentFluid(x, y, z, FluidKind.WATER) > 0) {
                                ctx.requireFluidTank().insert(FluidStack.water(1L));
                                return 1;
                            }
                            return 0;
                        })
                        .build());
        itemBridge.registerBoundMachine(api.items(), tankItem);

        // Sample multiblock: bridge_marker on top of an iron block.
        SlimefunItemId markerId = SlimefunItemId.parse("slimefun:bridge_marker");
        api.multiblocks()
                .register(MultiblockDefinition.builder(markerId)
                        .displayName("Bridge Pedestal")
                        .pattern(MultiblockPattern.builder()
                                .origin(StructureBlockMatcher.slimefun(markerId))
                                .at(0, -1, 0, StructureBlockMatcher.vanilla("minecraft:iron_block"))
                                .rotatable(false)
                                .build())
                        .handler(interaction -> {
                            Slimefun.LOGGER.info(
                                    "Multiblock {} activated by {}",
                                    interaction.definition().displayName(),
                                    interaction.playerName());
                            return true;
                        })
                        .build());

        // Sample addon listeners: dust use + marker block break.
        SlimefunItemId dustId = SlimefunItemId.parse("slimefun:bridge_dust");
        api.listeners()
                .onItemUse(dustId, context -> {
                    Slimefun.LOGGER.info(
                            "Bridge dust used by {} (target={})",
                            context.playerName(),
                            context.targetBlockId().orElse("air"));
                    return true;
                });
        api.listeners()
                .onSlimefunBlockBreak(markerId, context -> {
                    Slimefun.LOGGER.info(
                            "Bridge marker broken by {} at {},{},{}",
                            context.playerName(),
                            context.x(),
                            context.y(),
                            context.z());
                    return false;
                });

        SlimefunItemId bridgeGroupId = SlimefunItemId.parse("slimefun:guide_bridge");
        api.guide()
                .itemGroups()
                .register(ItemGroup.builder(bridgeGroupId)
                        .displayName("Bridge Samples")
                        .tier(0)
                        .items(markerId, dustId, generatorId)
                        .build());
        // Locked follow-up group (opens after Bridge Samples is fully researched).
        SlimefunItemId lockedGroupId = SlimefunItemId.parse("slimefun:guide_bridge_advanced");
        api.guide()
                .itemGroups()
                .register(ItemGroup.builder(lockedGroupId)
                        .displayName("Bridge Advanced")
                        .tier(1)
                        .lockedParent(bridgeGroupId)
                        .items(PortableFluidGameEvents.PORTABLE_TANK_ID)
                        .build());

        SlimefunItemId researchId = SlimefunItemId.parse("slimefun:research_bridge");
        api.guide()
                .researches()
                .register(Research.builder(researchId)
                        .displayName("Bridge Basics")
                        .cost(10)
                        .unlock(markerId, dustId, generatorId)
                        .build());

        // Sample recipe: cobblestone (vanilla) + bridge_dust -> bridge_marker
        api.recipes()
                .register(SlimefunRecipe.ofIngredients(
                        markerId,
                        RecipeType.ENHANCED_CRAFTING_TABLE,
                        RecipeIngredient.ofVanilla("minecraft:cobblestone"),
                        RecipeIngredient.ofSlimefun(dustId)));

        // Ancient Altar sample: dust catalyst + cobble pedestal -> marker
        api.recipes()
                .register(SlimefunRecipe.ofIngredients(
                        markerId,
                        RecipeType.ANCIENT_ALTAR,
                        RecipeIngredient.ofSlimefun(dustId),
                        RecipeIngredient.ofVanilla("minecraft:cobblestone")));
        AncientAltarRitual.findRecipe(
                        api.recipes(),
                        LogicalItemStack.ofSlimefun(dustId, 1),
                        java.util.List.of(LogicalItemStack.ofVanilla("minecraft:cobblestone", 1)))
                .orElseThrow(() -> new IllegalStateException("ancient altar sample match failed"));

        // Portable tank item (Fluid.ITEM capability)
        SlimefunItem portableTank =
                new SlimefunItem(PortableFluidGameEvents.PORTABLE_TANK_ID, "Portable Tank");
        itemBridge.registerBoundItem(api.items(), portableTank);

        // Advanced API samples: fluid tank, food, combat projectile, wireless, ore, env check.
        FluidTank tank = FluidTank.create(8_000L, "minecraft:water");
        tank.insert(FluidStack.water(1_000L));
        api.fluids().addTank(tank);

        api.foods()
                .register(FoodComponent.builder(dustId)
                        .nutrition(2)
                        .saturation(0.4f)
                        .effect(FoodEffect.of("minecraft:speed", 200, 0))
                        .build());

        api.combat()
                .registerProjectile(ProjectileDefinition.builder(
                                SlimefunItemId.parse("slimefun:bridge_bolt"))
                        .sourceItem(dustId)
                        .baseDamage(4.0f)
                        .speed(1.5f)
                        .damageType(DamageType.PROJECTILE)
                        .build());
        api.combat().onToolDamage(dustId, (ctx, amount) -> amount * 1.25f);

        var channel = api.wireless().createChannel("bridge-link", NetworkChannelType.ITEM);
        WirelessEndpoint endpoint = WirelessEndpoint.create(
                MachineLocation.of("minecraft:overworld", 0, 64, 0),
                NetworkChannelType.ITEM,
                WirelessEndpoint.Role.BIDIRECTIONAL);
        api.wireless().addEndpoint(endpoint);
        api.wireless().bind(endpoint.id(), channel.id());
        api.storage().create(10_000L);

        api.worldgen()
                .registerOre(OreFeatureDefinition.builder(SlimefunItemId.parse("slimefun:bridge_ore"))
                        .oreBlock(markerId)
                        .replaceBlock("minecraft:stone")
                        .veinSize(5)
                        .countPerChunk(6)
                        .yRange(-32, 48)
                        .biome("#minecraft:is_overworld")
                        .dimension("minecraft:overworld")
                        .build());

        api.worldgen()
                .registerStructure(StructureFeatureDefinition.builder(
                                SlimefunItemId.parse("slimefun:bridge_ruin"))
                        .schematicId("slimefun:bridge_ruin")
                        .placeBlock(markerId.toString())
                        .rarityWeight(32)
                        .yRange(40, 80)
                        .biome("#minecraft:is_overworld")
                        .dimension("minecraft:overworld")
                        .build());

        StaticWorldEnvironmentView env = new StaticWorldEnvironmentView("minecraft:overworld")
                .setCell(0, 64, 0, StaticWorldEnvironmentView.Cell.water())
                .raining(true);
        if (env.countAdjacentFluid(1, 64, 0, FluidKind.WATER) < 0) {
            throw new IllegalStateException("env sample failed");
        }
    }

    public MinecraftItemBridge itemBridge() {
        return itemBridge;
    }

    public EnergyNetworkFeBridge energyFeBridge() {
        return energyFeBridge;
    }

    public FluidNetworkCapBridge fluidCapBridge() {
        return fluidCapBridge;
    }

    public SlimefunApi getApi() {
        return api;
    }

    /**
     * Returns the loaded mod instance.
     *
     * @throws IllegalStateException if the mod has not been constructed yet
     */
    public static Slimefun getInstance() {
        if (instance == null) {
            throw new IllegalStateException("Slimefun is not loaded yet");
        }
        return instance;
    }

    public static boolean isLoaded() {
        return instance != null;
    }

    /**
     * Convenience for addons: {@code Slimefun.api()} instead of {@code getInstance().getApi()}.
     */
    public static SlimefunApi api() {
        return getInstance().getApi();
    }
}
