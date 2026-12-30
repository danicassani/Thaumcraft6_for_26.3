package thaumcraft;

import com.mojang.logging.LogUtils;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import org.slf4j.Logger;
import thaumcraft.config.ThaumcraftConfig;
import thaumcraft.persistence.PlayerWarpStore;

@Mod(Thaumcraft.MODID)
public final class Thaumcraft {
    public static final String MODID = "thaumcraft";
    public static final Logger LOGGER = LogUtils.getLogger();

    public Thaumcraft(IEventBus modBus, ModContainer container) {
        Registrar.register(modBus);
        modBus.addListener(thaumcraft.transfer.BlockCapabilities::register);
        modBus.addListener(thaumcraft.aura.AuraNetwork::registerPayloads);
        modBus.addListener(thaumcraft.equipment.AccessoryMenuAccess::registerPayloads);
        modBus.addListener(thaumcraft.equipment.CloudJump::registerPayloads);
        modBus.addListener(thaumcraft.research.InventoryInspection::registerPayloads);
        modBus.addListener(thaumcraft.research.ResearchFeedback::registerPayloads);
        modBus.addListener(thaumcraft.research.ScanInspection::registerPayloads);
        modBus.addListener(thaumcraft.thaumaturgy.PlanControls::registerPayloads);
        modBus.addListener(thaumcraft.thaumaturgy.FocalName::registerPayloads);
        modBus.addListener(thaumcraft.warp.WarpFeedback::registerPayloads);
        container.registerConfig(ModConfig.Type.CLIENT, ThaumcraftConfig.CLIENT, "thaumcraft-client.toml");
        container.registerConfig(ModConfig.Type.SYNCED, ThaumcraftConfig.SERVER, "thaumcraft-server.toml");
        modBus.addListener(FMLCommonSetupEvent.class, event ->
            LOGGER.info("Thaumcraft initialized: building blocks, materials, thaumium equipment, food, colored lights, persistent aura, growing crystals, arcane crafting, flux rifts and persistent research"));
        thaumcraft.worldgen.MagicalForest.register();
        PlayerWarpStore.registerEvents();
        thaumcraft.research.ResearchEvents.register();
        thaumcraft.aura.AuraManager.registerEvents();
        thaumcraft.aura.AuraNetwork.register();
        thaumcraft.aura.AuraCommands.register();
    }
}
