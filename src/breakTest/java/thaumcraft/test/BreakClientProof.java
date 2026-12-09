package thaumcraft.test;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.SubscribeEvent;
@EventBusSubscriber(modid="thaumcraft",value=Dist.CLIENT)
public final class BreakClientProof {
 static boolean ready,cleared;
 @SubscribeEvent public static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post e){if(!System.getProperty("thaumcraft.breakProbe","").equals("client"))return;var mc=Minecraft.getInstance();if(mc.level==null||mc.player==null)return;
  var progress=mc.level.destructionProgress().get(BreakClient.Q.asLong());
  if(!ready&&progress!=null&&progress.stream().anyMatch(p->p.getProgress()>=4&&p.getProgress()<=8)){BreakClient.cracks=true;ready=true;thaumcraft.Thaumcraft.LOGGER.info("BREAK74_CLIENT_CRACKS_OK: native destruction-progress packets render gradual Rotura");}
  if(!cleared&&BreakClient.stage==4&&mc.level.getBlockState(BreakClient.Q).isAir()&&(progress==null||progress.isEmpty())){cleared=true;thaumcraft.Thaumcraft.LOGGER.info("BREAK74_CLIENT_CLEAR_OK: block removal and crack cleanup synchronized");}
 }
}
