package thaumcraft.client;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import thaumcraft.content.SimpleContent;
import thaumcraft.thaumaturgy.ExchangeSelection;
@EventBusSubscriber(modid="thaumcraft",value=Dist.CLIENT)
public final class ExchangeHud {
 @SubscribeEvent public static void layers(RegisterGuiLayersEvent e){e.registerAboveAll(SimpleContent.id("exchange_sample"),(g,time)->{
  var mc=Minecraft.getInstance();if(mc.player==null||mc.level==null||mc.gui.hud.isHidden())return;var caster=mc.player.getMainHandItem();if(!ExchangeSelection.supports(caster))return;var sample=ExchangeSelection.selected(caster);if(sample.isEmpty())return;
  int width=Math.min(mc.font.width(sample.getHoverName()),Math.max(0,mc.getWindow().getGuiScaledWidth()-42));
  g.fill(5,27,30+width,48,0xAA20152D);g.item(sample,7,29);g.text(mc.font,mc.font.plainSubstrByWidth(sample.getHoverName().getString(),width),27,34,0xB3E9D2FA,false);
 });}
}
