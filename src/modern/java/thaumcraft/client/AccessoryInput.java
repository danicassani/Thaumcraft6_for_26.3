package thaumcraft.client;
import net.minecraft.client.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import thaumcraft.equipment.AccessoryMenuAccess;
@EventBusSubscriber(modid="thaumcraft",value=Dist.CLIENT)
public final class AccessoryInput {
 private static final KeyMapping OPEN=new KeyMapping("key.thaumcraft.accessories",com.mojang.blaze3d.platform.InputConstants.KEY_B,KeyMapping.Category.INVENTORY);
 @SubscribeEvent public static void keys(RegisterKeyMappingsEvent e){e.register(OPEN);}
 @SubscribeEvent public static void setup(RegisterMenuScreensEvent e){e.register(AccessoryMenuAccess.MENU.get(),AccessoryScreen::new);}
 @SubscribeEvent public static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post e){var mc=Minecraft.getInstance();while(OPEN.consumeClick())if(mc.player!=null&&mc.gui.screen()==null)AccessoryMenuAccess.request();}
}
