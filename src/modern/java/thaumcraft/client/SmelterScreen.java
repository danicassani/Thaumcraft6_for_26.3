package thaumcraft.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import thaumcraft.alchemy.AlchemyMenu;
import thaumcraft.alchemy.SmelterRules;

public final class SmelterScreen extends AbstractContainerScreen<AlchemyMenu> {
    private static final Identifier TEXTURE=Identifier.fromNamespaceAndPath("thaumcraft","textures/gui/gui_smelter.png");
    private static final int WIDTH=176, HEIGHT=166;
    private static final int ESSENTIA_CAPACITY=256;

    public SmelterScreen(AlchemyMenu menu,Inventory inventory,Component title){
        super(menu,inventory,title,WIDTH,HEIGHT);
    }

    @Override protected void extractLabels(GuiGraphicsExtractor graphics,int mouseX,int mouseY){}

    @Override public void extractBackground(GuiGraphicsExtractor graphics,int mouseX,int mouseY,float partialTick){
        super.extractBackground(graphics,mouseX,mouseY,partialTick);
        sprite(graphics,0,0,0,0,WIDTH,HEIGHT);
        sprite(graphics,AlchemyMenu.SMELTER_REMAINDER_X-1,AlchemyMenu.SMELTER_REMAINDER_Y-1,7,83,18,18);

        int essentia=0;
        for(int i=0;i<AlchemyMenu.ASPECTS.size();i++)essentia+=menu.value(8+i);
        gauge(graphics,80,26,176,16,20,menu.value(4),menu.value(5));
        gauge(graphics,106,13,216,9,46,menu.value(6),menu.value(7));
        gauge(graphics,61,12,200,8,48,essentia,ESSENTIA_CAPACITY);
        sprite(graphics,60,8,232,0,10,55);

        if(menu.value(1)==0){
            if(over(mouseX,mouseY,51,3,73,65))
                graphics.setTooltipForNextFrame(font,Component.translatable("alchemy.thaumcraft.invalid"),mouseX,mouseY);
        }else if(over(mouseX,mouseY,60,8,10,55)){
            graphics.setTooltipForNextFrame(font,Component.translatable("alchemy.thaumcraft.stored",essentia,ESSENTIA_CAPACITY),mouseX,mouseY);
        }else if(over(mouseX,mouseY,106,13,9,46)){
            graphics.setTooltipForNextFrame(font,Component.translatable("alchemy.thaumcraft.burning",menu.value(4),menu.value(6),menu.value(7)),mouseX,mouseY);
        }else if(over(mouseX,mouseY,51,3,73,65)&&!over(mouseX,mouseY,80,8,16,16)&&!over(mouseX,mouseY,80,48,16,16)){
            graphics.setTooltipForNextFrame(font,Component.translatable("alchemy.thaumcraft.upgrades",
                SmelterRules.efficiency(menu.value(45)),menu.value(46),menu.value(48),menu.value(47)),mouseX,mouseY);
        }
    }

    private boolean over(int mouseX,int mouseY,int x,int y,int width,int height){
        return mouseX>=leftPos+x&&mouseX<leftPos+x+width&&mouseY>=topPos+y&&mouseY<topPos+y+height;
    }

    private void gauge(GuiGraphicsExtractor graphics,int x,int y,int u,int width,int height,int amount,int capacity){
        if(capacity<=0||amount<=0)return;
        int filled=(int)(Math.min(amount,capacity)*(long)height/capacity);
        if(filled==0)return;
        int offset=height-filled;
        sprite(graphics,x,y+offset,u,offset,width,filled);
    }

    private void sprite(GuiGraphicsExtractor graphics,int x,int y,int u,int v,int width,int height){
        graphics.blit(RenderPipelines.GUI_TEXTURED,TEXTURE,leftPos+x,topPos+y,u,v,width,height,256,256);
    }
}
