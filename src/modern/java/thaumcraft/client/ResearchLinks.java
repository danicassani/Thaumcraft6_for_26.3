package thaumcraft.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import thaumcraft.research.ResearchAtlas;

final class ResearchLinks {
    static final Identifier ATLAS=ResearchIcons.texture("gui/gui_research_browser");
    private static final int GRID=24;

    private ResearchLinks(){}

    static void draw(GuiGraphicsExtractor graphics,ResearchAtlas.Topic child,ResearchAtlas.Topic parent,
                     ResearchAtlas.Camera camera,int left,int top,boolean met,boolean reverse,boolean sibling){
        var start=reverse!=sibling?parent:child;
        var end=reverse!=sibling?child:parent;
        int dx=Math.round(end.x()-start.x()),dy=Math.round(end.y()-start.y());
        int columns=Math.abs(dx)/GRID,rows=Math.abs(dy)/GRID;
        int right=Integer.signum(dx),down=Integer.signum(dy);
        if(columns==0&&rows==0)return;
        int color=sibling?(met?0xff4d4d66:0xff303040):(met?0xff999999:0xff333333);

        graphics.pose().pushMatrix();
        graphics.pose().translate(left+(float)camera.screenX(start.x()),top+(float)camera.screenY(start.y()));
        graphics.pose().scale((float)camera.zoom());
        if(!sibling){
            int arrow;
            if(reverse?right!=0:down==0)arrow=(reverse?right:-right)<0?160:128;
            else arrow=(reverse?down:-down)>0?64:96;
            tile(graphics,(reverse?dx:0)-16,(reverse?dy:0)-16,arrow,112,32,color);
        }

        boolean bend=columns>0&&rows>0;
        boolean wide=columns>1&&rows>1;
        int verticalEnd=rows-(wide?1:0);
        for(int row=1;row<verticalEnd;row++)
            tile(graphics,-12,row*down*GRID-12,0,228,GRID,color);

        if(bend){
            int corner=(down<0?2:0)+(right>0?1:0);
            int x=-12-(wide&&right<0?GRID:0);
            int y=verticalEnd*down*GRID-12-(wide&&down<0?GRID:0);
            tile(graphics,x,y,wide?corner*48:48+corner*24,wide?180:228,wide?48:GRID,color);
        }

        for(int column=wide?2:1;column<columns;column++)
            tile(graphics,column*right*GRID-12,dy-12,24,228,GRID,color);
        graphics.pose().popMatrix();
    }

    private static void tile(GuiGraphicsExtractor graphics,int x,int y,int u,int v,int size,int tint){
        graphics.blit(RenderPipelines.GUI_TEXTURED,ATLAS,x,y,u,v,size,size,size,size,256,256,tint);
    }
}
