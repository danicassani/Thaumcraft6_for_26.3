package thaumcraft.client;

import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import thaumcraft.Thaumcraft;
import thaumcraft.equipment.CloudJump;

@EventBusSubscriber(modid = Thaumcraft.MODID, value = Dist.CLIENT)
public final class CloudJumpInput {
    private static boolean pressed;

    @SubscribeEvent
    public static void tick(ClientTickEvent.Pre event) {
        var client = Minecraft.getInstance();
        var player = client.player;
        boolean down = client.options.keyJump.isDown();

        // Sample before vanilla moves the player off the ground for the same key press.
        if (down && !pressed && player != null && client.gui.screen() == null && !player.onGround()) {
            CloudJump.request();
        }
        pressed = down;
    }
}
