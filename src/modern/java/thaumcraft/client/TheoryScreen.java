package thaumcraft.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import thaumcraft.Thaumcraft;
import thaumcraft.research.ResearchCatalog;
import thaumcraft.research.ResearchSounds;
import thaumcraft.theory.TheoryCards;
import thaumcraft.theory.TheoryContent;
import thaumcraft.theory.TheoryMenu;

@Mod.EventBusSubscriber(modid=Thaumcraft.MODID,value=Dist.CLIENT)
public final class TheoryScreen extends AbstractContainerScreen<TheoryMenu> {
    private static final Identifier BOARD=ResearchIcons.texture("gui/gui_research_table");
    private static final Identifier BASE=ResearchIcons.texture("gui/gui_base");
    private static final Identifier PAPER=ResearchIcons.texture("gui/paper");
    private static final Identifier GILDED=ResearchIcons.texture("gui/papergilded");
    private static final int DECK_X=65, PLAYED_X=191, CARD_Y=38;
    private static final int BOARD_WIDTH=255;
    private final List<ArtButton> cards=new ArrayList<>(),aids=new ArrayList<>();
    private final float[] displayed=new float[7];
    private ArtButton start,draw,finish,cancel;
    private int previousScale=-1,fittedScale=-1,previousCount=-1,previousPlayed=-1;
    private int chosenX=DECK_X,chosenY=CARD_Y;
    private long drewAt,playedAt;

    public TheoryScreen(TheoryMenu menu,Inventory inventory,Component title){super(menu,inventory,title,BOARD_WIDTH,255);}
    @SubscribeEvent public static void register(FMLClientSetupEvent event){
        event.enqueueWork(()->net.minecraft.client.gui.screens.MenuScreens.register(TheoryContent.MENU.get(),TheoryScreen::new));
    }

    private Component text(String key,Object... values){return Component.translatable("theory.thaumcraft."+key,values);}
    private void send(int action){
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId,menu.packet(action));
        if(action==1||action==7||action==8)minecraft.player.playSound(ResearchSounds.CLACK.get(),.4F,1);
    }
    private ArtButton control(String key,int x,int y,int w,int h,int action){
        return addRenderableWidget(new ArtButton(leftPos+x,topPos+y,w,h,text(key),"control",action,b->send(action)));
    }

    @Override protected void init(){
        var window=minecraft.getWindow();
        if(previousScale<0||window.getGuiScale()!=fittedScale)previousScale=window.getGuiScale();
        int fit=Math.max(1,Math.min(previousScale,Math.min(window.getWidth()/365,window.getHeight()/265)));
        if(window.getGuiScale()!=fit)window.setGuiScale(fit);
        fittedScale=fit;width=window.getGuiScaledWidth();height=window.getGuiScaledHeight();
        super.init();cards.clear();aids.clear();
        start=control("start",96,16,64,13,1);
        finish=control("finish",PLAYED_X-35,90,70,13,7);
        cancel=control("cancel",92,161,72,13,8);
        draw=addRenderableWidget(new ArtButton(leftPos+16,topPos+44,98,112,text("draw"),"deck",0,b->send(menu.value(5)>0?3:2)));
        for(int i=0;i<3;i++){
            int index=i;
            cards.add(addRenderableWidget(new ArtButton(leftPos,topPos+CARD_Y,82,106,Component.empty(),"card",i,b->{
                chosenX=b.getX()+b.getWidth()/2-leftPos;
                chosenY=b.getY()-topPos;
                minecraft.player.playSound(ResearchSounds.PAGE_TURN.get(),.47F,1);
                send(4+index);
            })));
        }
        for(int i=0;i<TheoryCards.AID_KEYS.size();i++){
            int index=i;
            aids.add(addRenderableWidget(new ArtButton(leftPos,topPos+85,18,18,aidName(i),"aid",i,b->send(10+index))));
        }
        containerTick();
    }

    @Override public void removed(){super.removed();if(previousScale>0)minecraft.getWindow().setGuiScale(previousScale);}
    @Override protected void extractLabels(GuiGraphicsExtractor graphics,int mouseX,int mouseY){}

    private int count(){int n=0;for(int i=0;i<cards.size();i++)if(menu.card(i)!=null)n++;return n;}
    private String key(TheoryCards.Card card){return card.kind().name().toLowerCase(Locale.ROOT);}
    private Component title(TheoryCards.Card card){return text("card."+key(card));}
    private Component effect(TheoryCards.Card card){
        if(card.kind()==TheoryCards.Kind.NOTATION)return text("effect.notation",ResearchIcons.name(card.category()),ResearchIcons.name(card.b()));
        return text("effect."+key(card),card.kind()==TheoryCards.Kind.INFUSE?Integer.toString(card.amount()):ResearchIcons.name(card.category()),card.amount());
    }
    private Component description(TheoryCards.Card card,int index){
        var description=effect(card).copy().append("\n").append(text("card_cost",card.cost()));
        for(var need:card.needs())
            description.append("\n").append(text(need.consume()?"consume":"keep",need.stack().getHoverName()));
        String reason=menu.cardReason(index);
        if(!reason.equals("ready"))description.append("\n").append(text("blocked."+reason));
        return description;
    }

    @Override public void containerTick(){
        super.containerTick();
        if(start==null)return;
        int state=menu.value(1),n=count(),played=menu.value(7);
        boolean owned=menu.value(2)==1;
        if(n>0&&previousCount==0){
            drewAt=System.currentTimeMillis();
            minecraft.player.playSound(ResearchSounds.PAGE.get(),.65F,1);
        }
        if(played>previousPlayed&&previousPlayed>=0){
            playedAt=System.currentTimeMillis();
            minecraft.player.playSound(ResearchSounds.WRITE.get(),.42F,1);
        }
        if(state==1)java.util.Arrays.fill(displayed,0);
        previousCount=n;previousPlayed=played;

        start.visible=state==1;start.active=menu.value(10)==1;
        String startHint=menu.value(11)==0?"locked":!TheoryContent.ink(menu.getSlot(0).getItem(),1)?"blocked.ink":
            !menu.getSlot(1).hasItem()?"blocked.paper":Integer.bitCount(menu.value(9))>=menu.value(4)?"blocked.inspiration":"supplies";
        start.tip(text(startHint));
        finish.visible=state==3&&n==0;finish.active=menu.canFinish();
        finish.tip(text(owned?"finish_hint":"blocked.owner"));
        cancel.visible=state==2;cancel.active=owned;
        cancel.tip(text(owned?"cancel_hint":"blocked.owner"));

        draw.visible=state==2&&n==0;draw.active=menu.value(12)==1;
        draw.setMessage(text(menu.value(5)>0?"bonus":"draw"));
        draw.tip(menu.value(12)==1?text("draw_hint",menu.value(5)>0?3:2):text(owned?"blocked.paper":"blocked.owner"));
        for(int i=0;i<cards.size();i++){
            var button=cards.get(i);
            var card=menu.card(i);
            button.visible=card!=null;button.active=owned&&menu.value(21+i*8+6)==1;
            if(card==null)continue;
            button.setMessage(title(card));
            button.tip(description(card,i));
        }
        positionCards();
        int available=Integer.bitCount(menu.value(8)),index=0;
        for(int i=0;i<aids.size();i++){
            var button=aids.get(i);
            button.visible=state==1&&(menu.value(8)&(1<<i))!=0;
            button.active=button.visible;
            if(!button.visible)continue;
            int row=index/6,columns=Math.min(6,available-row*6);
            button.setX(leftPos+128-columns*11+(index%6)*22);button.setY(topPos+85+row*24);index++;
            var help=button.getMessage().copy().append("\n").append(text("aid_cost"));
            for(var card:TheoryCards.AIDS.get(TheoryCards.AID_KEYS.get(i)).stream().distinct().toList())
                help.append("\n").append(text("card."+card.name().toLowerCase(Locale.ROOT)));
            button.tip(help);
        }
    }

    private float transition(long start,int duration){return Math.clamp((System.currentTimeMillis()-start)/(float)duration,0,1);}
    private float ease(float f){return f*f*(3-2*f);}

    private void positionCards(){
        int n=count();
        for(int i=0;i<n;i++){
            var button=cards.get(i);
            int center=128+(2*i-n+1)*42;
            float travel=ease(transition(drewAt+i*35,200));
            button.setX(leftPos+Math.round(DECK_X+(center-DECK_X)*travel)-button.getWidth()/2);
            button.setY(topPos+CARD_Y-Math.round(10*(float)Math.sin(travel*Math.PI)));
            button.active=travel>=.88F&&menu.value(2)==1&&menu.value(21+i*8+6)==1;
        }
    }

    private void bulb(GuiGraphicsExtractor graphics,int x,int y,boolean lit){
        graphics.blit(RenderPipelines.GUI_TEXTURED,BASE,x,y,lit?32:48,96,8,8,16,16,256,256);
    }
    private void fitted(GuiGraphicsExtractor g,Component text,int x,int y,int w,int h,float maximum,int color,boolean centered){
        float scale=maximum;
        var lines=font.split(text,Math.max(1,(int)(w/scale)));
        while(lines.size()*9*scale>h&&scale>.36F){scale-=.025F;lines=font.split(text,Math.max(1,(int)(w/scale)));}
        g.pose().pushMatrix();g.pose().translate(x,y);g.pose().scale(scale,scale);
        int lineY=0;
        for(var line:lines){g.text(font,line,centered?Math.round((w/scale-font.width(line))/2):0,lineY,color,false);lineY+=9;}
        g.pose().popMatrix();
    }

    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float partial){
        super.extractBackground(g,mx,my,partial);
        g.blit(RenderPipelines.GUI_TEXTURED,BOARD,leftPos,topPos,0,0,255,255,256,256);
        positionCards();
        int state=menu.value(1),max=menu.value(4),current=menu.value(3)-(state==1?Integer.bitCount(menu.value(9)):0);
        for(int i=0;i<max;i++)bulb(g,leftPos+128-max*5+i*10,topPos+(state==1?55:16),i<current);
        if(state==2||state==3){
            renderPiles(g,state==3);
            renderProgress(g,mx,my,state==3);
        }
        if(state==4||menu.value(2)==0)
            fitted(g,text(state==4?"invalid":"owner"),leftPos+46,topPos+29,164,18,.75F,0xffefb0a0,true);
    }

    private void renderPiles(GuiGraphicsExtractor g,boolean finished){
        int n=count(),played=menu.value(7);
        if(!finished&&(n==0||transition(drewAt,300)<1)){
            int sheets=Math.min(7,1+menu.getSlot(1).getItem().getCount()/4);
            for(int i=0;i<sheets;i++)paper(g,leftPos+DECK_X+i%3-2,topPos+CARD_Y+i%4,1F,(i%3-1)*.025F,false);
        }
        if(played==0)return;
        for(int i=0;i<Math.min(played,7);i++)
            paper(g,leftPos+PLAYED_X+i%3-1,topPos+CARD_Y+i%5,.95F,(i%3-1)*.045F,false);
        var last=menu.lastCard();
        if(last==null)return;
        float travel=ease(transition(playedAt,260));
        if(n==0||travel<1){
            int x=leftPos+Math.round(chosenX+(PLAYED_X-chosenX)*travel);
            int y=topPos+Math.round(chosenY+(CARD_Y-chosenY)*travel);
            face(g,last,x,y,.81F-.10F*travel,true,false);
        }
    }

    private void renderProgress(GuiGraphicsExtractor g,int mx,int my,boolean finished){
        var order=new ArrayList<Integer>();
        for(int i=0;i<7;i++){
            int target=menu.value(14+i);
            displayed[i]+=(target-displayed[i])*.16F;
            if(Math.abs(target-displayed[i])<.2F)displayed[i]=target;
            if(target>0)order.add(i);
        }
        order.sort(Comparator.<Integer>comparingInt(i->menu.value(14+i)).reversed().thenComparing(i->ResearchCatalog.CATEGORIES.get(i)));
        int sideX=leftPos+BOARD_WIDTH+2;
        for(int row=0;row<order.size();row++){
            int i=order.get(row),y=topPos+16+row*20;
            ResearchIcons.category(g,i,sideX,y,16);
            boolean penalized=row>menu.value(6);
            int reward=menu.reward(i),unit=ResearchCatalog.progression("THEORY");
            var value=Component.literal(finished?"+"+reward+"/"+unit:Math.round(displayed[i])+"%");
            int color=(menu.value(13)&(1<<i))!=0?0xffaaa29a:penalized?0xffe6d9cd:0xff6ee4df;
            fitted(g,value,sideX+18,y+4,Math.max(15,width-sideX-21),12,.82F,color,false);
            if(mx>=sideX&&mx<width-3&&my>=y&&my<y+18){
                var tip=ResearchIcons.name(i).copy().append("\n").append(text("reward",reward,unit));
                if(penalized)tip.append("\n").append(text("penalty"));
                g.setTooltipForNextFrame(font,tip,mx,my);
            }
        }
    }

    private Component aidName(int index){
        String id=TheoryCards.AID_KEYS.get(index);
        return switch(id){
            case "minecraft:nether_portal"->text("aid.nether_portal");
            case "minecraft:end_portal"->text("aid.end_portal");
            default->aid(index).getHoverName();
        };
    }
    private ItemStack aid(int i){
        String id=TheoryCards.AID_KEYS.get(i);
        if(id.equals("minecraft:nether_portal"))return new ItemStack(Items.OBSIDIAN);
        if(id.equals("minecraft:end_portal"))return new ItemStack(Items.ENDER_EYE);
        return new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(id)));
    }

    private void paper(GuiGraphicsExtractor g,int x,int y,float scale,float angle,boolean gilded){
        g.pose().pushMatrix();g.pose().translate(x,y+64*scale);g.pose().rotate(angle);g.pose().scale(scale,scale);
        g.blit(RenderPipelines.GUI_TEXTURED,gilded?GILDED:PAPER,-64,-64,0,0,128,128,256,256,256,256);
        g.pose().popMatrix();
    }

    private void face(GuiGraphicsExtractor g,TheoryCards.Card card,int x,int y,float scale,boolean enabled,boolean hover){
        paper(g,x,y,scale,0,card.aid());
        g.pose().pushMatrix();g.pose().translate(x-50*scale,y);g.pose().scale(scale,scale);
        int cost=card.cost();
        if(cost<0)fitted(g,Component.literal("+"),32,11,10,10,.7F,0xffaa7c25,true);
        for(int i=0;i<Math.abs(cost);i++)bulb(g,50-Math.abs(cost)*5+i*10,11,true);
        int color=enabled?0xff30241b:0xff817364;
        fitted(g,title(card),5,25,90,17,.72F,color,true);
        fitted(g,effect(card),5,43,90,61,.70F,color,false);
        var needs=card.needs();
        for(int i=0;i<needs.size();i++){
            int iconX=50-needs.size()*10+i*20;
            g.item(needs.get(i).stack(),iconX,106);
            if(needs.get(i).consume())g.text(font,"!",iconX+12,107,0xffa35d15,false);
        }
        if(hover&&enabled)g.fill(7,122,94,123,0xffb78947);
        g.pose().popMatrix();
    }

    private final class ArtButton extends Button {
        private final String art;
        private final int ref;
        private Component currentTip;
        ArtButton(int x,int y,int w,int h,Component message,String art,int ref,OnPress press){
            super(x,y,w,h,message,press,DEFAULT_NARRATION);this.art=art;this.ref=ref;
        }
        void tip(Component tooltip){
            if(tooltip.equals(currentTip))return;
            currentTip=tooltip;setTooltip(Tooltip.create(tooltip));
        }
        @Override protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float partial){
            int x=getX(),y=getY();
            switch(art){
                case "control"->{
                    int color=active?(ref==8?0xffaf5f50:0xff82ae72):0xff77716a;
                    g.blit(RenderPipelines.GUI_TEXTURED,BASE,x,y,37,66,width,height,51,13,256,256,color);
                    fitted(g,getMessage(),x+2,y+3,width-4,height-3,.7F,isHovered&&active?0xffffe8a4:0xffffffff,true);
                }
                case "aid"->{
                    if((menu.value(9)&(1<<ref))!=0)g.blit(RenderPipelines.GUI_TEXTURED,BASE,x,y,0,96,18,18,16,16,256,256);
                    g.item(aid(ref),x+1,y+1);
                    if(isHovered)g.fill(x,y+17,x+18,y+18,0xffffd98b);
                }
                case "deck"->{
                    fitted(g,getMessage(),x+6,y+43,86,26,.76F,active?0xff674a30:0xffa99c86,true);
                    if(menu.value(5)>0)bulb(g,x+44,y+27,true);
                }
                default->{
                    var card=menu.card(ref);
                    if(card!=null)face(g,card,x+width/2,y,isHovered&&active?.88F:.81F,active,isHovered);
                }
            }
        }
    }
}
