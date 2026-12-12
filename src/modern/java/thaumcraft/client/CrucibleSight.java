package thaumcraft.client;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.phys.BlockHitResult;
import thaumcraft.alchemy.*;
import thaumcraft.research.ScanTarget;
/** Contents are distinct from the aspects of the crucible block itself. */
public final class CrucibleSight {
 public static AlchemyMachine target(){var mc=Minecraft.getInstance();if(mc.player==null||mc.level==null||mc.gui.screen()!=null||(!ScanTarget.holdingMeter(mc.player)&&!thaumcraft.equipment.FortressMasks.hasGoggles(mc.player))||!(mc.hitResult instanceof BlockHitResult hit)||!mc.level.hasChunkAt(hit.getBlockPos())||mc.player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(hit.getBlockPos()))>64)return null;
  return mc.level.getBlockEntity(hit.getBlockPos()) instanceof AlchemyMachine m&&m.kind()==AlchemyBlock.Kind.CRUCIBLE&&m.supported()?m:null;
 }
 public static boolean draw(GuiGraphicsExtractor graphics){
  var machine=target();
  if(machine==null||machine.aspects().isEmpty())return false;
  var mc=Minecraft.getInstance();
  int screenWidth=mc.getWindow().getGuiScaledWidth(),screenHeight=mc.getWindow().getGuiScaledHeight();
  var icons=new InventoryAspects.Row(machine.aspects(),Math.max(1,Math.min(6,(screenWidth-24)/45)));
  int width=icons.getWidth(mc.font),height=icons.getHeight(mc.font);
  int x=Math.max(4,Math.min(screenWidth/2+18,screenWidth-width-5));
  int y=Math.max(4,Math.min(screenHeight/2+12,screenHeight-height-26));
  icons.extractImage(mc.font,x,y,width,height,graphics);
  return true;
 }
 private CrucibleSight(){}
}
