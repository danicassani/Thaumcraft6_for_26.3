package thaumcraft.client;

import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import thaumcraft.Thaumcraft;
import thaumcraft.aura.AuraNetwork;

@EventBusSubscriber(modid = Thaumcraft.MODID, value = Dist.CLIENT)
public final class AuraClientLifecycle {
    private AuraClientLifecycle() {}
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut event) { AuraNetwork.clearClient(); }
    @SubscribeEvent public static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post event) {
        var minecraft = Minecraft.getInstance(); var snapshot = AuraNetwork.clientSnapshot();
        if (snapshot != null && (minecraft.level == null || minecraft.player == null ||
            !minecraft.level.dimension().identifier().equals(snapshot.dimension()) || minecraft.player.chunkPosition().pack() != snapshot.chunk()))
            AuraNetwork.clearClient();
    }
}
