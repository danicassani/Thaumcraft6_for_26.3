package thaumcraft.client;

import java.util.Locale;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import thaumcraft.aura.AuraCell;

final class AuraGauge {
    private static final Identifier HUD=ResearchIcons.texture("gui/hud");
    private static final float SCALE_MAX=525F;
    private static final int CAPACITY=64, BOTTOM=74, LIQUID_X=7;

    record Levels(int visTop,int fluxTop,int baseMarker){}

    private AuraGauge(){}

    static Levels levels(AuraCell cell){
        float vis=Math.min(1,cell.vis()/SCALE_MAX),flux=Math.min(1,cell.flux()/SCALE_MAX);
        float scale=1/Math.max(1,vis+flux);
        int visHeight=Math.round(CAPACITY*vis*scale);
        int totalHeight=Math.round(CAPACITY*(vis+flux)*scale);
        int baseHeight=Math.round(CAPACITY*cell.base()/SCALE_MAX*scale);
        return new Levels(BOTTOM-visHeight,BOTTOM-totalHeight,BOTTOM-2-baseHeight);
    }

    static void draw(GuiGraphicsExtractor graphics,Font font,AuraCell cell,int tick,boolean showValues){
        var levels=levels(cell);
        drawLiquid(graphics,levels.visTop(),BOTTOM,96,56+Math.floorMod(tick,CAPACITY),0xffb366e6,0x80ffffff);
        drawLiquid(graphics,levels.fluxTop(),levels.visTop(),104,120-Math.floorMod(tick/3,CAPACITY),0xff401a4d,0x80b366ff);
        graphics.blit(RenderPipelines.GUI_TEXTURED,HUD,3,1,72,48,16,80,256,256);
        graphics.blit(RenderPipelines.GUI_TEXTURED,HUD,4,levels.baseMarker(),117,61,14,5,256,256);
        if(showValues){
            if(cell.vis()>0)drawValue(graphics,font,levels.visTop(),cell.vis(),0xffeeaaff);
            if(cell.flux()>0)drawValue(graphics,font,levels.fluxTop()-4,cell.flux(),0xffaa11bb);
        }
    }

    private static void drawLiquid(GuiGraphicsExtractor graphics,int top,int bottom,int u,int v,int tint,int glints){
        int height=bottom-top;
        if(height<=0)return;
        graphics.blit(RenderPipelines.GUI_TEXTURED,HUD,LIQUID_X,top,88,56,8,height,8,CAPACITY,256,256,tint);
        graphics.blit(RenderPipelines.GUI_TEXTURED,HUD,LIQUID_X,top,u,v,8,height,8,height,256,256,glints);
    }

    private static void drawValue(GuiGraphicsExtractor graphics,Font font,int y,float value,int color){
        graphics.pose().pushMatrix();
        graphics.pose().translate(18,y);
        graphics.pose().scale(.5F,.5F);
        graphics.text(font,String.format(Locale.ROOT,"%.1f",value),0,0,color,true);
        graphics.pose().popMatrix();
    }
}
