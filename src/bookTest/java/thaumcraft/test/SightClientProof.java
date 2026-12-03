package thaumcraft.test;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import thaumcraft.aura.AuraNetwork;
import thaumcraft.research.*;
import thaumcraft.client.ScanSparkleParticle;
import thaumcraft.client.ThaumometerSight;
@Mod.EventBusSubscriber(modid="thaumcraft",value=Dist.CLIENT)
public final class SightClientProof {
 static boolean unseen,known,block,mob,aura;
 static int awayTicks,thirdPersonTicks;
 static final Set<String> lit=new HashSet<>();
 @SubscribeEvent public static void tick(TickEvent.ClientTickEvent.Post e) throws ReflectiveOperationException{
  if(!System.getProperty("thaumcraft.bookProbe","").equals("sight-client")||!SightClientScene.ready)return;
  var mc=Minecraft.getInstance();if(mc.player==null||mc.level==null)return;
  var sample=AuraNetwork.clientSnapshot();
  if(!aura&&sample!=null&&sample.chunk()==mc.player.chunkPosition().pack()&&sample.cell().base()==224
      &&sample.cell().vis()>0&&sample.cell().flux()>0){
   aura=true;
   thaumcraft.Thaumcraft.LOGGER.info("AURA87_GAUGE_READY {}",sample.cell());
  }
  long sparks=sparkles();
  if(!ScanTarget.holdingMeter(mc.player)){
   if(++awayTicks>=5)ScanProbe.check(sparks==0,"Put-away thaumometer kept visible sparkles");
   if(awayTicks==5)thaumcraft.Thaumcraft.LOGGER.info("SIGHT86_PUT_AWAY_OK");
   return;
  }
  awayTicks=0;
  if(!mc.options.getCameraType().isFirstPerson()){
   if(++thirdPersonTicks>=5)ScanProbe.check(sparks==0,"Third-person view kept visible sparkles");
   if(thirdPersonTicks==5)thaumcraft.Thaumcraft.LOGGER.info("SIGHT86_THIRD_PERSON_OK");
   return;
  }
  thirdPersonTicks=0;
  var snapshot=ThaumometerSight.visible();if(snapshot==null)return;
  if(snapshot.scannable()&&sparks>0&&lit.add(snapshot.identity()))
   thaumcraft.Thaumcraft.LOGGER.info("SIGHT86_SPARKLES_OK {}",snapshot.identity());
  if(snapshot.known())ScanProbe.check(sparks==0,"Studied target kept visible blue sparkles");
  if(snapshot.identity().equals("item:minecraft:diamond")){
   if(!snapshot.known()){ScanProbe.check(snapshot.scannable()&&snapshot.aspects().isEmpty(),"Unseen item exposed aspect values");if(!unseen){unseen=true;thaumcraft.Thaumcraft.LOGGER.info("SIGHT61_PREVIEW_UNKNOWN_OK: authenticated target and no undiscovered aspects");}}
   else {ScanProbe.check(!snapshot.scannable()&&!snapshot.aspects().isEmpty(),"Known item lacked its aspects");if(!known){known=true;thaumcraft.Thaumcraft.LOGGER.info("SIGHT61_PREVIEW_KNOWN_OK: received per-item aspect icons and quantities");}}
  }
  if(snapshot.known()&&snapshot.identity().equals("item:minecraft:glass")&&!block){block=true;thaumcraft.Thaumcraft.LOGGER.info("SIGHT61_PREVIEW_BLOCK_OK");}
  if(snapshot.known()&&snapshot.identity().equals("entity:minecraft:cow")&&!mob){mob=true;thaumcraft.Thaumcraft.LOGGER.info("SIGHT61_PREVIEW_MOB_OK");}
 }
 private static long sparkles() throws ReflectiveOperationException{
  var field=ThaumometerSight.class.getDeclaredField("sparkles");
  field.setAccessible(true);
  return ((List<?>)field.get(null)).stream()
      .filter(particle->particle instanceof ScanSparkleParticle spark&&spark.isAlive()).count();
 }
}
