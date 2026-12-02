package thaumcraft.client;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.BitSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.AddGuiOverlayLayersEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import thaumcraft.content.SimpleContent;
import thaumcraft.research.ResearchAtlas;
import thaumcraft.research.ResearchCatalog;
import thaumcraft.research.ResearchFeedback;
import thaumcraft.research.ResearchSounds;

@Mod.EventBusSubscriber(modid="thaumcraft",value=Dist.CLIENT)
public final class ResearchHud {
    private record Flight(ResearchFeedback.Notice notice, int age, int lane) {
        Flight tick(){return new Flight(notice,age+1,lane);}
    }
    private static final ArrayDeque<ResearchFeedback.Notice> gains=new ArrayDeque<>(), toasts=new ArrayDeque<>();
    private static final ArrayList<Flight> flights=new ArrayList<>();
    private static final BitSet fresh=new BitSet(), pages=new BitSet();
    private static int clock,lastLaunch=-8,bookFade,toastAge,nextLane;
    private static ResearchFeedback.Notice toast;

    private ResearchHud() {}

    static boolean fresh(int topic){return fresh.get(topic);}
    static boolean newPage(int topic){return pages.get(topic);}
    static void markFresh(int topic){fresh.set(topic);}
    static void viewed(int topic){fresh.clear(topic);pages.clear(topic);}

    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut event){
        ResearchFeedback.clear();
        gains.clear();toasts.clear();flights.clear();fresh.clear();pages.clear();
        clock=0;lastLaunch=-8;bookFade=0;toastAge=0;nextLane=0;toast=null;
    }

    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent.Post event){
        var client=Minecraft.getInstance();
        if(client.player==null||client.level==null||client.isPaused())return;
        clock++;
        for(var notice=ResearchFeedback.poll();notice!=null;notice=ResearchFeedback.poll()){
            switch(notice.kind()){
                case OBSERVATION,THEORY -> addGain(notice);
                case DISCOVERY -> fresh.set(notice.index());
                case COMPLETE -> {fresh.set(notice.index());enqueue(toasts,notice);}
                case ADDENDUM -> {pages.set(notice.index());enqueue(toasts,notice);}
            }
        }
        flights.removeIf(f->f.age()>=46);
        flights.replaceAll(Flight::tick);
        if(!gains.isEmpty()&&clock-lastLaunch>=8){
            flights.add(new Flight(gains.removeFirst(),0,nextLane++%5));
            lastLaunch=clock;
            client.player.playSound(ResearchSounds.LEARN.get(),.47F,1);
        }
        bookFade=flights.isEmpty()?Math.max(0,bookFade-1):Math.min(14,bookFade+3);
        if(toast==null||++toastAge>=90){toast=toasts.pollFirst();toastAge=0;}
    }

    private static void addGain(ResearchFeedback.Notice notice){
        int total=notice.amount();
        for(var pending=gains.iterator();pending.hasNext();){
            var queued=pending.next();
            if(queued.kind()!=notice.kind()||queued.index()!=notice.index())continue;
            total=Math.min(thaumcraft.research.KnowledgeState.MAX_POINTS,total+queued.amount());
            pending.remove();
            break;
        }
        gains.addLast(new ResearchFeedback.Notice(notice.kind(),notice.index(),total));
    }

    private static void enqueue(ArrayDeque<ResearchFeedback.Notice> queue,ResearchFeedback.Notice notice){
        if(queue.size()>=24)queue.removeFirst();
        queue.addLast(notice);
    }

    @SubscribeEvent public static void layers(AddGuiOverlayLayersEvent event){
        event.getLayeredDraw().add(SimpleContent.id("research_feedback"),(graphics,time)->{
            if(Minecraft.getInstance().gui.screen()==null)draw(graphics);
        });
    }

    @SubscribeEvent public static void screen(ScreenEvent.Render.Post event){
        if(event.getScreen() instanceof ResearchScreen||event.getScreen() instanceof TheoryScreen)draw(event.getGuiGraphics());
    }

    private static void draw(GuiGraphicsExtractor graphics){
        var client=Minecraft.getInstance();
        if(client.player==null||client.level==null||client.gui.hud.isHidden())return;
        int w=client.getWindow().getGuiScaledWidth(),h=client.getWindow().getGuiScaledHeight();
        if(bookFade>0)ResearchIcons.book(graphics,w-25,h-24,20,255*bookFade/14);
        for(var flight:flights){
            float age=flight.age(),travel=Math.clamp((age-12)/32F,0,1);
            float easing=travel*travel*(3-2*travel);
            int endX=w-15,endY=h-14,startX=Math.max(24,w*3/4-14-flight.lane()*11),startY=Math.max(30,h*2/3-flight.lane()*7);
            int x=Math.round(startX+(endX-startX)*easing),y=Math.round(startY+(endY-startY)*easing-25*(float)Math.sin(travel*Math.PI));
            int size=Math.round((7+13*Math.min(1,age/8))*(1-.82F*easing));
            var notice=flight.notice();
            ResearchIcons.knowledge(graphics,notice.kind()==ResearchFeedback.Kind.THEORY,x-size/2,y-size/2,size);
            ResearchIcons.category(graphics,notice.index(),x,y,Math.max(3,size/2));
            if(notice.amount()>1&&age<30)
                graphics.text(client.font,"+"+notice.amount(),x+size/2+3,y-3,0xffffe2a2,true);
            if(age<12||age>39){
                int spread = age<12?4+(int)age:6+(int)age-39;
                for(int i=0;i<4;i++){
                    int sx=x+(i%2==0?spread:-spread),sy=y+(i<2?spread:-spread);
                    graphics.fill(sx-2,sy,sx+3,sy+1,0xc0ffcb65);
                    graphics.fill(sx,sy-2,sx+1,sy+3,0xc0ffcb65);
                }
            }
        }
        if(toast!=null){
            float eased=Math.min(1,Math.min(toastAge,90-toastAge)/10F);
            int x=w-Math.round(164*eased),y=8;
            graphics.fill(x,y,x+158,y+30,0xf02a1c24);
            graphics.fill(x,y,x+158,y+1,0xff92674b);
            graphics.fill(x,y+29,x+158,y+30,0xff92674b);
            var entry=ResearchCatalog.ENTRIES.get(toast.index());
            ResearchIcons.topic(graphics,ResearchAtlas.TOPICS.get(entry.key()),x+5,y+7,16);
            String key=toast.kind()==ResearchFeedback.Kind.ADDENDUM?"new_page":"complete_title";
            graphics.text(client.font,Component.translatable("research.thaumcraft."+key),x+27,y+5,0xffffdda1,true);
            graphics.text(client.font,client.font.substrByWidth(Component.translatable(entry.name()),124).getString(),x+27,y+17,0xfff0dbc2,true);
        }
    }
}
