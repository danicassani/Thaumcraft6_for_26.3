package thaumcraft.transfer;

import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import thaumcraft.alchemy.AlchemyContent;
import thaumcraft.alchemy.AlchemyMachine;
import thaumcraft.devices.DeviceContent;
import thaumcraft.devices.RechargePedestalEntity;
import thaumcraft.devices.VisGeneratorEntity;
import thaumcraft.devices.VoidSiphonEntity;
import thaumcraft.infernal.InfernalContent;
import thaumcraft.infernal.InfernalFurnace;
import thaumcraft.infusion.InfusionContent;
import thaumcraft.infusion.InfusionPedestal;
import thaumcraft.mirrors.MirrorContent;
import thaumcraft.mirrors.MirrorEntity;
import thaumcraft.thaumatorium.Thaumatorium;
import thaumcraft.thaumatorium.ThaumatoriumContent;
import thaumcraft.utility.InventoryDevice;
import thaumcraft.utility.UtilityContent;
import thaumcraft.utility.WaterDevice;

public final class BlockCapabilities {
    private BlockCapabilities() {}

    public static void register(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.Item.BLOCK, AlchemyContent.TYPE.get(), AlchemyMachine::itemHandler);
        event.registerBlockEntity(Capabilities.Fluid.BLOCK, AlchemyContent.TYPE.get(), AlchemyMachine::fluidHandler);
        event.registerBlockEntity(Capabilities.Item.BLOCK, DeviceContent.PEDESTAL_TYPE.get(), RechargePedestalEntity::itemHandler);
        event.registerBlockEntity(Capabilities.Item.BLOCK, DeviceContent.SIPHON_TYPE.get(), VoidSiphonEntity::itemHandler);
        event.registerBlockEntity(Capabilities.Energy.BLOCK, DeviceContent.GENERATOR_TYPE.get(), VisGeneratorEntity::energyHandler);
        event.registerBlockEntity(Capabilities.Item.BLOCK, InfernalContent.TYPE.get(), InfernalFurnace::itemHandler);
        event.registerBlockEntity(Capabilities.Item.BLOCK, InfusionContent.PEDESTAL_TYPE.get(), InfusionPedestal::itemHandler);
        event.registerBlockEntity(Capabilities.Item.BLOCK, MirrorContent.TYPE.get(), MirrorEntity::itemHandler);
        event.registerBlockEntity(Capabilities.Item.BLOCK, ThaumatoriumContent.TYPE.get(), Thaumatorium::itemHandler);
        event.registerBlockEntity(Capabilities.Item.BLOCK, UtilityContent.WATER.get(), InventoryDevice::itemHandler);
        event.registerBlockEntity(Capabilities.Item.BLOCK, UtilityContent.SPRAYER.get(), InventoryDevice::itemHandler);
        event.registerBlockEntity(Capabilities.Fluid.BLOCK, UtilityContent.WATER.get(), WaterDevice::fluidHandler);
    }
}
