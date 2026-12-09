package thaumcraft.client;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import thaumcraft.Thaumcraft;

/** Common code never references this physical-client subscriber. */
@EventBusSubscriber(modid = Thaumcraft.MODID, value = Dist.CLIENT)
public final class ClientLifecycle {
    private ClientLifecycle() {}
    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        Thaumcraft.LOGGER.info("Thaumcraft client infrastructure initialized");
    }
}
