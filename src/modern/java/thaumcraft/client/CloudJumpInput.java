package thaumcraft.client;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.SubscribeEvent;
import thaumcraft.Thaumcraft;
@EventBusSubscriber(modid=Thaumcraft.MODID,value=Dist.CLIENT)
public final class CloudJumpInput {
    private static boolean pressed;
    @SubscribeEvent public static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post e){var mc=Minecraft.getInstance();boolean down=mc.player!=null&&mc.gui.screen()==null&&mc.options.keyJump.isDown();if(down&&!pressed&&mc.player!=null&&!mc.player.onGround())thaumcraft.equipment.CloudJump.request();pressed=down;}
}
