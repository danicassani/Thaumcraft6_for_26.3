package thaumcraft.client;

import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.AddGuiOverlayLayersEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import thaumcraft.Thaumcraft;
import thaumcraft.aura.AuraNetwork;
import thaumcraft.content.SimpleContent;
import thaumcraft.research.ScanTarget;

@Mod.EventBusSubscriber(modid=Thaumcraft.MODID,value=Dist.CLIENT)
public final class ThaumometerHud {
    private ThaumometerHud(){}
    @SubscribeEvent public static void layers(AddGuiOverlayLayersEvent event){event.getLayeredDraw().add(SimpleContent.id("thaumometer"),(graphics,time)->{
        var client=Minecraft.getInstance();if(client.player==null||client.level==null||client.gui.hud.isHidden())return;
        if(!ScanTarget.holdingMeter(client.player)&&!thaumcraft.equipment.FortressMasks.hasGoggles(client.player)&&!(client.player.getMainHandItem().getItem() instanceof thaumcraft.thaumaturgy.CasterItem))return;
        if(!CrucibleSight.draw(graphics))ThaumometerSight.draw(graphics);
        var snapshot=AuraNetwork.clientSnapshot();if(snapshot==null||!snapshot.dimension().equals(client.level.dimension().identifier())||snapshot.chunk()!=client.player.chunkPosition().pack())return;
        AuraGauge.draw(graphics,client.font,snapshot.cell(),client.player.tickCount,client.player.isShiftKeyDown());
    });}
}
