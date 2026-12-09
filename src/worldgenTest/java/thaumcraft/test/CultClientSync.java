package thaumcraft.test;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import thaumcraft.Thaumcraft;
import thaumcraft.warp.WarpMonster;
@EventBusSubscriber(modid="thaumcraft",value=Dist.CLIENT)
public final class CultClientSync{
 static boolean shown;
 @SubscribeEvent public static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post e){
  var mc=Minecraft.getInstance();if(shown||!CultProbe.ready||mc.level==null||mc.player==null||mc.gui.screen()!=null)return;
  boolean portal=false,minion=false;
  for(var entity:mc.level.entitiesForRendering())if(entity instanceof WarpMonster m){portal|=m.getUUID().equals(CultProbe.portalId)&&m.portalActive()&&m.portalAge()>50;minion|=m.kind==WarpMonster.Kind.KNIGHT||m.kind==WarpMonster.Kind.CLERIC;}
  if(portal&&minion){shown=true;Thaumcraft.LOGGER.info("CULT_SCREENSHOT_READY: synchronized active natural portal and wave");}
 }
}
