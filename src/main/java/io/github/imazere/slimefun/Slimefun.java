package io.github.imazere.slimefun;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.item.SlimefunItem;
import io.github.imazere.slimefun.api.item.SlimefunItemId;
import io.github.imazere.slimefun.bridge.command.SlimefunCommands;
import io.github.imazere.slimefun.bridge.energy.EnergyNetworkFeBridge;
import io.github.imazere.slimefun.bridge.item.MinecraftItemBridge;
import io.github.imazere.slimefun.registry.ModBlocks;
import io.github.imazere.slimefun.registry.ModItems;

/**
 * NeoForge entry point for Slimefun (core).
 *
 * <p>Hosts the public {@link SlimefunApi} facade and gameplay bridges (Minecraft item/block
 * binding, FE energy stubs, list-items command). Full content packs are out of scope here.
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
        NeoForge.EVENT_BUS.addListener(SlimefunCommands::onRegisterCommands);

        registerBridgeSamples();

        LOGGER.info(
                "Slimefun NeoForge gameplay bridges loaded (items={}, bindings={}, mod id: {})",
                api.items().size(),
                itemBridge.size(),
                MOD_ID);
    }

    /**
     * Registers a minimal sample item+block through the bridge so registry wiring is exercised
     * before addon wave 1 content arrives.
     */
    private void registerBridgeSamples() {
        SlimefunItem marker = new SlimefunItem(
                SlimefunItemId.parse("slimefun:bridge_marker"), "Bridge Marker");
        itemBridge.registerBoundBlock(api.items(), marker);

        // Item-only sample for the item-only bind path.
        SlimefunItem dust = new SlimefunItem(
                SlimefunItemId.parse("slimefun:bridge_dust"), "Bridge Dust");
        itemBridge.registerBoundItem(api.items(), dust);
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
