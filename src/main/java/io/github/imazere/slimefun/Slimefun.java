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
import io.github.imazere.slimefun.bridge.command.SlimefunCommands;
import io.github.imazere.slimefun.bridge.energy.EnergyNetworkFeBridge;
import io.github.imazere.slimefun.bridge.item.MinecraftItemBridge;
import io.github.imazere.slimefun.registry.ModBlockEntities;
import io.github.imazere.slimefun.registry.ModBlocks;
import io.github.imazere.slimefun.registry.ModItems;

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

    public Slimefun(IEventBus modEventBus, ModContainer modContainer) {
        instance = this;
        this.api = SlimefunApi.createDefault();
        this.itemBridge = new MinecraftItemBridge(MOD_ID, ModItems.ITEMS, ModBlocks.BLOCKS);
        this.energyFeBridge = new EnergyNetworkFeBridge(api.energy());

        ModBlocks.BLOCKS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITY_TYPES.register(modEventBus);
        NeoForge.EVENT_BUS.addListener(SlimefunCommands::onRegisterCommands);

        registerBridgeSamples();

        LOGGER.info(
                "Slimefun NeoForge loaded (items={}, bindings={}, machines={}, menus={}, multiblocks={}, listeners={}, groups={}, researches={}, recipes={}, mod id: {})",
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
                MOD_ID);
    }

    /**
     * Registers sample item/block/machine bindings so registry + place wiring are exercised before
     * addon wave content arrives.
     */
    private void registerBridgeSamples() {
        SlimefunItem marker = new SlimefunItem(
                SlimefunItemId.parse("slimefun:bridge_marker"), "Bridge Marker");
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
    }

    public MinecraftItemBridge itemBridge() {
        return itemBridge;
    }

    public EnergyNetworkFeBridge energyFeBridge() {
        return energyFeBridge;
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

    /**
     * Convenience for addons: {@code Slimefun.api()} instead of {@code getInstance().getApi()}.
     */
    public static SlimefunApi api() {
        return getInstance().getApi();
    }
}
